package com.efun.gobang.ai;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 分析棋形，供 AI 评估、走法排序、叉杀识别和禁手判定使用。
 *
 * <p>棋盘使用长度 225 的 {@code byte[]}，索引 {@code idx = x * 15 + y}
 * （x 为行下标，y 为列下标），取值 0=空、1=黑、2=白。</p>
 *
 * <p>评估用 9 格窗口（中心 + 两侧各 4 格）编码成 base-4 整数，预计算成
 * “窗口编码 → 棋形类型”的查表；再按难度感知度生成“编码 → 分值”表，
 * 每个窗口通过查表评分，整盘评估累加各窗口的分值。
 * 除四、五和长连外，棋形分值随感知度线性衰减；直线活三仅在新手档衰减。</p>
 *
 * <p>禁手判定直接扫描棋盘，不使用评估表；双三判定包含跳活三，并检查扩展落子的合法性。</p>
 */
public final class PatternAnalyzer {

    public static final int SIZE = 15;
    public static final int CELLS = SIZE * SIZE;

    public static final int EMPTY = 0;
    public static final int BLACK = 1;
    public static final int WHITE = 2;
    /** 窗口内的棋盘外/越界标记，仅用于查表编码。 */
    private static final int OFF = 3;

    /** 四个扫描方向（dx, dy）。 */
    public static final int[] DX = {1, 0, 1, 1};
    public static final int[] DY = {0, 1, 1, -1};

    // 棋形类型
    public static final int NONE = 0;
    public static final int ONE = 1;
    public static final int SLEEP_TWO = 2;
    public static final int LIVE_TWO = 3;
    public static final int SLEEP_THREE = 4;
    public static final int LIVE_THREE = 5;
    public static final int FOUR = 6;
    public static final int OPEN_FOUR = 7;
    public static final int FIVE = 8;
    public static final int OVERLINE = 9;
    /** 跳活三（{@code _X_XX_} / {@code _XX_X_}），基础分与直线活三相同。 */
    public static final int JUMP_LIVE_THREE = 10;

    /**
     * 各棋形的基础分。直线活三和跳活三都可一手补成活四，因此使用相同基础分。
     * 黑方双三是否为禁手，另由规则判定检查扩展落子的合法性。
     */
    public static final int[] BASE = {
            0,        // NONE
            1,        // ONE
            10,       // SLEEP_TWO
            100,      // LIVE_TWO
            300,      // SLEEP_THREE
            2000,     // LIVE_THREE
            6000,     // FOUR
            30000,    // OPEN_FOUR
            200000,   // FIVE
            150000,   // OVERLINE
            2000      // JUMP_LIVE_THREE
    };

    /** 叉杀排序加分（仅用于走法排序，不进局面分）。 */
    public static final int FORK_DOUBLE_THREE = 80_000;
    public static final int FORK_FOUR_THREE = 200_000;
    public static final int FORK_DOUBLE_FOUR = 500_000;

    // 排序用查表把“分值 + 叉杀相关棋形标记”打包进一个 int，避免每方向两次查表
    public static final int VALUE_MASK = (1 << 20) - 1;
    private static final int FLAG_SHIFT = 20;
    private static final int FLAG_FOUR = 1;   // 冲四/活四
    private static final int FLAG_THREE = 2;  // 活三（跳活三可见时也计入）

    // ==== 查表编码 ====
    private static final int W = 9;                      // 窗口长度
    private static final int CENTER = 4;                 // 中心下标
    private static final int CODE_COUNT = 1 << (2 * W);  // 262144
    private static final byte[] TYPE_BLACK = new byte[CODE_COUNT];
    private static final byte[] TYPE_WHITE = new byte[CODE_COUNT];

    static {
        int[] w = new int[W];
        for (int code = 0; code < CODE_COUNT; code++) {
            int center = (code >>> (2 * CENTER)) & 3;
            if (center == OFF) continue; // 中心越界
            if (center != WHITE) {       // 中心非白：黑方可落子/为黑子
                decode(code, w, BLACK, WHITE);
                TYPE_BLACK[code] = (byte) classify(w);
            }
            if (center != BLACK) {       // 中心非黑：白方可落子/为白子
                decode(code, w, WHITE, BLACK);
                TYPE_WHITE[code] = (byte) classify(w);
            }
        }
    }

    private PatternAnalyzer() {}

    /** 将窗口编码解码为“己方=1 / 空=0 / 阻挡=2”的视图，中心强制视为己方。 */
    private static void decode(int code, int[] w, int own, int opp) {
        for (int j = 0; j < W; j++) {
            int d = (code >>> (2 * j)) & 3;
            w[j] = (d == EMPTY) ? 0 : (d == own ? 1 : 2);
        }
        w[CENTER] = 1;
    }

    /** 对中心点所在的 9 格窗口做棋形分类。五连只按连续棋子判断。 */
    private static int classify(int[] w) {
        int run = windowRun(w, CENTER);
        if (run >= 6) return OVERLINE;
        if (run == 5) return FIVE;

        int wins = windowWinningPoints(w);
        if (wins >= 2) return OPEN_FOUR;
        if (wins == 1) return FOUR;

        boolean liveThree = false;
        for (int i = 0; i < W; i++) {
            if (w[i] != 0) continue;
            w[i] = 1;
            if (windowWinningPoints(w) >= 2) liveThree = true;
            w[i] = 0;
            if (liveThree) break;
        }
        if (liveThree) {
            int left = CENTER;
            int right = CENTER;
            while (left > 0 && w[left - 1] == 1) left--;
            while (right + 1 < W && w[right + 1] == 1) right++;
            boolean straight = right - left + 1 >= 3
                    && left > 0 && right + 1 < W && w[left - 1] == 0 && w[right + 1] == 0;
            return straight ? LIVE_THREE : JUMP_LIVE_THREE;
        }

        int left = CENTER - 1;
        while (left >= 0 && w[left] != 2) left--;
        int right = CENTER + 1;
        while (right < W && w[right] != 2) right++;
        // 只看能够与中心组成五连的无阻挡窗口，不能隔着对方棋子累计己方棋子。
        int own = 0;
        for (int start = Math.max(left + 1, CENTER - 4); start <= CENTER && start + 4 < right; start++) {
            int stones = 0;
            for (int i = start; i < start + 5; i++) if (w[i] == 1) stones++;
            own = Math.max(own, stones);
        }
        if (own == 0) return NONE;
        int open = ((left + 1 < CENTER && w[left + 1] == 0) ? 1 : 0)
                + ((right - 1 > CENTER && w[right - 1] == 0) ? 1 : 0);
        if (own >= 3 && open > 0) return SLEEP_THREE;
        if (own >= 2) return open >= 2 ? LIVE_TWO : (open == 1 ? SLEEP_TWO : NONE);
        if (open > 0) return ONE;
        return NONE;
    }

    private static int windowRun(int[] w, int center) {
        if (w[center] != 1) return 0;
        int n = 1;
        for (int i = center - 1; i >= 0 && w[i] == 1; i--) n++;
        for (int i = center + 1; i < W && w[i] == 1; i++) n++;
        return n;
    }

    /** 能补成包含中心点的连续五的空点数量。 */
    private static int windowWinningPoints(int[] w) {
        int count = 0;
        for (int i = 0; i < W; i++) {
            if (w[i] != 0) continue;
            w[i] = 1;
            if (windowRun(w, CENTER) >= 5) count++;
            w[i] = 0;
        }
        return count;
    }

    // ============================================================
    // 感知与分值表
    // ============================================================

    /**
     * 生成某难度感知度下的“窗口编码 → 分值 + 叉杀标记”打包查表。
     * 低 20 位是棋形分值，高位是 {@code FLAG_FOUR}/{@code FLAG_THREE}。
     *
     * @param clarity 0..100，盘面越复杂越低
     */
    public static int[] pointTable(int color, int clarity) {
        return pointTable(color, clarity, false);
    }

    /** 新手可衰减直线活三分值；棋形分类、叉杀标记和规则判断保持不变。 */
    public static int[] pointTable(int color, int clarity, boolean decayLiveThree) {
        byte[] types = (color == BLACK) ? TYPE_BLACK : TYPE_WHITE;
        int[] vals = new int[CODE_COUNT];
        for (int code = 0; code < CODE_COUNT; code++) {
            int t = types[code];
            if (t == NONE) continue;
            int base = BASE[t];
            boolean decays = switch (t) {
                case LIVE_THREE -> decayLiveThree;
                case FOUR, OPEN_FOUR, FIVE, OVERLINE -> false;
                default -> true;
            };
            int v = decays ? base * Math.max(0, Math.min(100, clarity)) / 100 : base;
            int flags = 0;
            if (t == FOUR || t == OPEN_FOUR) {
                flags = FLAG_FOUR;
            } else if (t == LIVE_THREE || (t == JUMP_LIVE_THREE && v > 0)) {
                flags = FLAG_THREE;
            }
            vals[code] = v | (flags << FLAG_SHIFT);
        }
        return vals;
    }

    /** 查表：窗口编码在指定颜色视角下的棋形类型。 */
    public static byte typeOf(int color, int code) {
        return (color == BLACK) ? TYPE_BLACK[code] : TYPE_WHITE[code];
    }

    // ============================================================
    // 对外接口
    // ============================================================

    /** 每个线程复用一个窗口缓冲，减少棋形分析时的数组分配。 */
    private static final ThreadLocal<int[]> SCRATCH = ThreadLocal.withInitial(() -> new int[W]);

    /**
     * 以 (x,y) 为“虚拟落子点”，沿方向 (dx,dy) 分类棋形。
     * 不修改棋盘：(x,y) 的既有值被忽略，视为 {@code color}。
     */
    public static int classifyAt(byte[] cells, int x, int y, int color, int dx, int dy) {
        return classifyAt(cells, x, y, color, dx, dy, SCRATCH.get());
    }

    /** 使用调用方提供的 scratch 数组，避免分配。 */
    public static int classifyAt(byte[] cells, int x, int y, int color, int dx, int dy, int[] w) {
        int own = color;
        for (int j = 0; j < W; j++) {
            int off = j - CENTER;
            int nx = x + dx * off, ny = y + dy * off;
            int v;
            if (nx < 0 || nx >= SIZE || ny < 0 || ny >= SIZE) v = OFF;
            else v = cells[nx * SIZE + ny];
            w[j] = (v == EMPTY) ? 0 : (v == own ? 1 : 2);
        }
        w[CENTER] = 1;
        return classify(w);
    }

    /** 构造以 (x,y) 为中心、沿 (dx,dy) 的 9 格窗口编码。 */
    static int windowCode(byte[] cells, int x, int y, int dx, int dy) {
        int code = 0;
        for (int j = 0; j < W; j++) {
            int off = j - CENTER;
            int nx = x + dx * off, ny = y + dy * off;
            int v;
            if (nx < 0 || nx >= SIZE || ny < 0 || ny >= SIZE) v = OFF;
            else v = cells[nx * SIZE + ny];
            code |= v << (2 * j);
        }
        return code;
    }

    /**
     * 单点“进攻 + 防守 + 叉杀”综合价值（用于走法排序）。
     * 同一窗口只构造一次编码，同时取双方视角的分值。
     *
     * @param tabOwn         己方打包查表（{@link #pointTable}）
     * @param tabOpp         对方打包查表
     * @param forkPerception 叉杀排序加分的比例，范围 0..100；0 表示不加分
     */
    public static int pointScore(byte[] cells, int idx,
                                 int[] tabOwn, int[] tabOpp, int forkPerception) {
        if (cells[idx] != EMPTY) return 0;
        int x = idx / SIZE, y = idx % SIZE;
        int total = 0;
        int fours = 0, threes = 0;
        for (int d = 0; d < 4; d++) {
            int code = windowCode(cells, x, y, DX[d], DY[d]);
            int pw = tabOwn[code];
            int po = tabOpp[code];
            total += (pw & VALUE_MASK) + (po & VALUE_MASK);
            if (forkPerception > 0) {
                int f = (pw >>> FLAG_SHIFT) & 3;
                if ((f & FLAG_FOUR) != 0) fours++;
                else if ((f & FLAG_THREE) != 0) threes++;
            }
        }
        if (forkPerception > 0) {
            switch (forkClassOf(fours, threes)) {
                case 3: total += FORK_DOUBLE_FOUR * forkPerception / 100; break;
                case 2: total += FORK_FOUR_THREE * forkPerception / 100; break;
                case 1: total += FORK_DOUBLE_THREE * forkPerception / 100; break;
                default: break;
            }
        }
        return total;
    }

    /** 由“四的数量 / 活三的数量”得到叉杀类别：0=无，1=双三，2=四三，3=双四。 */
    private static int forkClassOf(int fours, int threes) {
        if (fours >= 2) return 3;
        if (fours >= 1 && threes >= 1) return 2;
        if (threes >= 2) return 1;
        return 0;
    }

    /**
     * 落子后的叉杀类别。
     *
     * @return 0=无；1=双活三；2=四三；3=双四
     */
    public static int forkClass(byte[] cells, int x, int y, int color, boolean jumpVisible) {
        int fours = 0, threes = 0;
        for (int d = 0; d < 4; d++) {
            int code = windowCode(cells, x, y, DX[d], DY[d]);
            int t = typeOf(color, code);
            if (t == FOUR || t == OPEN_FOUR) fours++;
            else if (t == LIVE_THREE || (jumpVisible && t == JUMP_LIVE_THREE)) threes++;
        }
        return forkClassOf(fours, threes);
    }

    /**
     * (x,y) 落 {@code color} 后是否连成五（含虚拟中心）。
     */
    public static boolean fiveAt(byte[] cells, int x, int y, int color) {
        for (int d = 0; d < 4; d++) {
            if (runLength(cells, x, y, color, DX[d], DY[d]) >= 5) return true;
        }
        return false;
    }

    /** 该点是否形成至少一个恰好五连；本项目的黑方禁手判定优先检查五连。 */
    public static boolean exactFiveAt(byte[] cells, int x, int y, int color) {
        for (int d = 0; d < 4; d++) {
            if (runLength(cells, x, y, color, DX[d], DY[d]) == 5) return true;
        }
        return false;
    }

    /** 按当前禁手开关判断虚拟落子是否合法。 */
    public static boolean isLegalMove(byte[] cells, int x, int y, int color, boolean banEnabled) {
        if (!inside(x, y) || cells[x * SIZE + y] != EMPTY) return false;
        return !banEnabled || color != BLACK || banType(cells, x, y) == null;
    }

    /** 按当前规则判断虚拟落子是否获胜。 */
    public static boolean isWinningMove(byte[] cells, int x, int y, int color, boolean banEnabled) {
        if (!inside(x, y) || cells[x * SIZE + y] != EMPTY) return false;
        if (color == BLACK && banEnabled) return exactFiveAt(cells, x, y, color);
        return fiveAt(cells, x, y, color);
    }

    /** 含虚拟中心的连续同色长度（扫到边界或异色为止，用于五连/长连判定）。 */
    private static int runLength(byte[] cells, int x, int y, int color, int dx, int dy) {
        int count = 1;
        for (int i = 1; i < SIZE; i++) {
            int nx = x + dx * i, ny = y + dy * i;
            if (nx < 0 || nx >= SIZE || ny < 0 || ny >= SIZE) break;
            if (cells[nx * SIZE + ny] == color) count++;
            else break;
        }
        for (int i = 1; i < SIZE; i++) {
            int nx = x - dx * i, ny = y - dy * i;
            if (nx < 0 || nx >= SIZE || ny < 0 || ny >= SIZE) break;
            if (cells[nx * SIZE + ny] == color) count++;
            else break;
        }
        return count;
    }

    /** 落子后是否形成四（冲四或活四），用于强制手识别。 */
    public static boolean createsFour(byte[] cells, int x, int y, int color) {
        return createsFour(cells, x, y, color, SCRATCH.get());
    }

    /** 使用调用方提供的 scratch 数组，避免分配。 */
    public static boolean createsFour(byte[] cells, int x, int y, int color, int[] w) {
        for (int d = 0; d < 4; d++) {
            int t = classifyAt(cells, x, y, color, DX[d], DY[d], w);
            if (t == FOUR || t == OPEN_FOUR) return true;
        }
        return false;
    }

    /** 落子是否直接成五。 */
    public static boolean createsFive(byte[] cells, int x, int y, int color) {
        return fiveAt(cells, x, y, color);
    }

    // ============================================================
    // 禁手（仅黑方）：长连、三三、四四
    // ============================================================

    /** 是否长连禁手（黑连成 6 子及以上）。 */
    public static boolean isOverline(byte[] cells, int x, int y) {
        for (int d = 0; d < 4; d++) {
            if (runLength(cells, x, y, BLACK, DX[d], DY[d]) >= 6) return true;
        }
        return false;
    }

    /**
     * 判断黑方在 (x,y) 落子是否禁手。
     * 本项目的判定顺序：恰好五连优先（即使其他方向长连也返回非禁手），
     * 否则依次判长连、四四、三三；白方不调用该黑方禁手入口。
     * 四按棋子集合去重；活三含跳活三，且须能经合法黑手扩展成活四。
     * 判定会暂放黑子并在 finally 中恢复，因此 cells 必须是调用方独占的快照或搜索棋盘。
     *
     * @return 禁手类型文案，非禁手返回 null
     */
    public static String banType(byte[] cells, int x, int y) {
        if (cells == null || !inside(x, y) || cells[x * SIZE + y] != EMPTY) return null;
        return banType(cells, x, y, new RuleContext());
    }

    public static boolean isForbiddenForBlack(byte[] cells, int x, int y) {
        return banType(cells, x, y) != null;
    }

    private static String banType(byte[] cells, int x, int y, RuleContext context) {
        if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
        RuleKey key = new RuleKey(boardHash(cells), x * SIZE + y);
        if (context.cache.containsKey(key)) return context.cache.get(key);

        int idx = x * SIZE + y;
        cells[idx] = BLACK;
        String result;
        try {
        if (exactFivePlaced(cells, x, y)) {
            result = null;
        } else if (isOverline(cells, x, y)) {
            result = "长连禁手";
        } else if (fourSets(cells, x, y).size() >= 2) {
            result = "四四禁手";
        } else if (trueThreeSets(cells, x, y, context).size() >= 2) {
            result = "三三禁手";
        } else {
            result = null;
        }
        } finally {
            cells[idx] = EMPTY;
        }
        context.cache.put(key, result);
        return result;
    }

    private static boolean exactFivePlaced(byte[] cells, int x, int y) {
        for (int d = 0; d < 4; d++) {
            if (placedRunLength(cells, x, y, BLACK, DX[d], DY[d]) == 5) return true;
        }
        return false;
    }

    /** 枚举由最后一手形成的“四”，相同四子集合只计一次。 */
    private static Set<String> fourSets(byte[] cells, int x, int y) {
        Set<String> sets = new HashSet<>();
        int anchor = x * SIZE + y;
        for (int d = 0; d < 4; d++) {
            int dx = DX[d], dy = DY[d];
            for (int start = -4; start <= 0; start++) {
                int[] stones = new int[4];
                int sn = 0, empty = -1;
                boolean valid = true, hasAnchor = false;
                for (int k = 0; k < 5; k++) {
                    int nx = x + (start + k) * dx, ny = y + (start + k) * dy;
                    if (!inside(nx, ny)) { valid = false; break; }
                    int p = nx * SIZE + ny;
                    int v = cells[p];
                    if (v == BLACK) {
                        if (sn < 4) stones[sn++] = p;
                        if (p == anchor) hasAnchor = true;
                    } else if (v == EMPTY && empty < 0) {
                        empty = p;
                    } else {
                        valid = false;
                        break;
                    }
                }
                if (valid && hasAnchor && sn == 4 && empty >= 0
                        && runLength(cells, empty / SIZE, empty % SIZE, BLACK, dx, dy) == 5) {
                    sets.add(stoneKey(stones, 4));
                }
            }
        }
        return sets;
    }

    /**
     * 收集用于双三判定的三子集合，相同集合只计一次。
     * 几何候选不足两个时直接返回；否则检查合法扩展，找到两个真三即停止。
     */
    private static Set<String> trueThreeSets(byte[] cells, int x, int y, RuleContext context) {
        Set<String> sets = new HashSet<>();
        Map<String, java.util.List<Integer>> candidates = new HashMap<>();
        int anchor = x * SIZE + y;
        for (int d = 0; d < 4; d++) {
            int dx = DX[d], dy = DY[d];
            for (int off = -4; off <= 4; off++) {
                if (off == 0) continue;
                int ex = x + off * dx, ey = y + off * dy;
                if (!inside(ex, ey)) continue;
                int extension = ex * SIZE + ey;
                if (cells[extension] != EMPTY || exactFiveAt(cells, ex, ey, BLACK)) continue;
                cells[extension] = BLACK;
                try {
                for (int start = -3; start <= 0; start++) {
                    int sx = x + start * dx, sy = y + start * dy;
                    int beforeX = sx - dx, beforeY = sy - dy;
                    int afterX = sx + 4 * dx, afterY = sy + 4 * dy;
                    if (!inside(beforeX, beforeY) || !inside(afterX, afterY)) continue;
                    if (cells[beforeX * SIZE + beforeY] != EMPTY
                            || cells[afterX * SIZE + afterY] != EMPTY) continue;
                    if (runLength(cells, beforeX, beforeY, BLACK, dx, dy) != 5
                            || runLength(cells, afterX, afterY, BLACK, dx, dy) != 5) continue;
                    int[] triple = new int[3];
                    int tn = 0;
                    boolean allBlack = true, hasAnchor = false, hasExtension = false;
                    for (int k = 0; k < 4; k++) {
                        int p = (sx + k * dx) * SIZE + sy + k * dy;
                        if (cells[p] != BLACK) { allBlack = false; break; }
                        if (p == anchor) hasAnchor = true;
                        if (p == extension) hasExtension = true;
                        else if (tn < 3) triple[tn++] = p;
                    }
                    if (allBlack && hasAnchor && hasExtension && tn == 3) {
                        candidates.computeIfAbsent(stoneKey(triple, 3), k -> new java.util.ArrayList<>()).add(extension);
                    }
                }
                } finally {
                    cells[extension] = EMPTY;
                }
            }
        }
        // 单个几何三不可能形成双三，无须递归扩展无关空点。
        if (candidates.size() < 2) return candidates.keySet();
        for (Map.Entry<String, java.util.List<Integer>> candidate : candidates.entrySet()) {
            for (int extension : candidate.getValue()) {
                if (banType(cells, extension / SIZE, extension % SIZE, context) == null) {
                    sets.add(candidate.getKey());
                    break;
                }
            }
            if (sets.size() >= 2) break;
        }
        return sets;
    }

    private static int placedRunLength(byte[] cells, int x, int y, int color, int dx, int dy) {
        int count = 1;
        for (int sign : new int[]{-1, 1}) {
            for (int i = 1; i < SIZE; i++) {
                int nx = x + sign * dx * i, ny = y + sign * dy * i;
                if (!inside(nx, ny) || cells[nx * SIZE + ny] != color) break;
                count++;
            }
        }
        return count;
    }

    private static String stoneKey(int[] stones, int count) {
        java.util.Arrays.sort(stones, 0, count);
        StringBuilder b = new StringBuilder(count * 4);
        for (int i = 0; i < count; i++) b.append(stones[i]).append(',');
        return b.toString();
    }

    private static boolean inside(int x, int y) {
        return x >= 0 && x < SIZE && y >= 0 && y < SIZE;
    }

    private static long boardHash(byte[] cells) {
        long h = 0xcbf29ce484222325L;
        for (byte cell : cells) h = (h ^ cell) * 0x100000001b3L;
        return h;
    }

    private record RuleKey(long board, int move) {}

    private static final class RuleContext {
        private final Map<RuleKey, String> cache = new HashMap<>();
    }
}
