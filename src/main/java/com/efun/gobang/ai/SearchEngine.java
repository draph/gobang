package com.efun.gobang.ai;

import com.efun.gobang.constant.GameConst;

import java.util.Arrays;
import java.util.List;

/**
 * 通过迭代加深搜索选择落子，使用 negamax、PVS、置换表和 VCF 威胁搜索。
 *
 * <p>negamax 统一双方视角；PVS 对后续候选先做窄窗验证，必要时重新搜索。
 * 置换表缓存相同棋盘及行棋方的结果，killer/history 影响展开顺序；
 * VCF 只探索连续冲四等强制威胁。候选裁剪和搜索预算会限制搜索范围。</p>
 * <p>同一引擎含可变棋盘和缓存，不可并发执行 search；由 AIController 的单线程执行器串行使用。</p>
 *
 * <p>搜索在私有 {@link Board} 上进行，不修改真实棋盘。达到预算时通过 {@code stopped}
 * 标记退出迭代加深。未完成的深度不更新最终落子；尚未完成任何深度时返回预选的合法手。</p>
 */
public final class SearchEngine {

    public static final int WIN = 1_000_000_000;
    private static final int INF = Integer.MAX_VALUE / 2;
    private static final int MATE = WIN - 1000;
    private static final int MAX_PLY = 64;

    private static final int TT_BITS = 20;
    private static final int TT_SIZE = 1 << TT_BITS;
    private static final int TT_MASK = TT_SIZE - 1;
    private static final byte TT_EXACT = 0, TT_LOWER = 1, TT_UPPER = 2;

    /** 威胁搜索中“无强制杀”的距离标记。 */
    private static final int INF_DIST = 1_000_000;

    private final Board board = new Board();
    private final Evaluator evaluator = new Evaluator();
    private final OpeningBook openingBook;
    private final java.util.Random rng;
    private final boolean[] forced = new boolean[MAX_PLY];
    private java.util.function.BooleanSupplier cancelled = () -> false;
    private long nodeLimit;
    private String stopReason = "depth";
    private int clarity;

    public String getStopReason() { return stopReason; }
    public int getClarity() { return clarity; }

    private void checkCancellation() {
        if (cancelled.getAsBoolean() || Thread.currentThread().isInterrupted()) {
            throw new java.util.concurrent.CancellationException();
        }
    }

    private boolean stop() {
        checkCancellation();
        if (stopped) return true;
        if (nodes >= nodeLimit) { stopped = true; stopReason = "nodes"; }
        else if (System.nanoTime() >= deadline) { stopped = true; stopReason = "time"; }
        return stopped;
    }

    // 置换表
    private final long[] ttKey = new long[TT_SIZE];
    private final int[] ttDepth = new int[TT_SIZE];
    private final int[] ttScore = new int[TT_SIZE];
    private final int[] ttMove = new int[TT_SIZE];
    private final byte[] ttFlag = new byte[TT_SIZE];

    // 搜索缓冲（按 ply 复用，避免每节点分配）
    private final int[][] moveBuf = new int[MAX_PLY][];
    private final int[][] scoreBuf = new int[MAX_PLY][];
    private final int[][] killer = new int[MAX_PLY][2];
    private final int[] history = new int[Board.CELLS];
    private final int[] scratch = new int[9];

    private int aiColor, oppColor;
    private Difficulty diff;
    private boolean banEnabled;
    private long deadline;
    private boolean stopped;
    private long nodes;
    private int lastDepth;

    // 难度感知：每步搜索开始时按盘面复杂度重建
    private int[] valsBlack;
    private int[] valsWhite;
    private int forkPerception;

    public SearchEngine() {
        this(new java.util.Random());
    }

    /** 注入固定种子可复现白方第二手和大师黑方第三手的选点。 */
    public SearchEngine(java.util.Random rng) {
        this(rng, OpeningBook.defaultBook());
    }

    SearchEngine(java.util.Random rng, OpeningBook openingBook) {
        this.rng = java.util.Objects.requireNonNull(rng);
        this.openingBook = java.util.Objects.requireNonNull(openingBook);
        for (int i = 0; i < MAX_PLY; i++) {
            moveBuf[i] = new int[Board.CELLS];
            scoreBuf[i] = new int[Board.CELLS];
            killer[i][0] = -1;
            killer[i][1] = -1;
        }
    }

    public long getNodes() {
        return nodes;
    }

    public int getLastDepth() {
        return lastDepth;
    }

    /**
     * 搜索最佳落子。
     *
     * @return 落子索引（{@code x*15+y}），无合法手返回 -1
     */
    public int search(int[][] chess, int side, Difficulty diff, boolean ban) {
        return search(chess, side, diff, ban, () -> false, diff.nodeBudget, diff.timeBudgetMs);
    }

    public int search(int[][] chess, int side, Difficulty diff, boolean ban,
                      java.util.function.BooleanSupplier cancelled, long nodeLimit, int timeMs) {
        this.cancelled = cancelled;
        this.nodeLimit = nodeLimit;
        this.deadline = timeMs <= 0 ? Long.MAX_VALUE : System.nanoTime() + timeMs * 1_000_000L;
        this.lastDepth = 0;
        this.stopReason = "depth";
        checkCancellation();
        this.aiColor = side;
        this.oppColor = other(side);
        this.diff = diff;
        // 规则不随难度改变。
        this.banEnabled = ban;
        this.stopped = false;
        this.nodes = 0;
        board.syncFrom(chess, side);
        Arrays.fill(ttKey, 0L);
        Arrays.fill(history, 0);
        for (int i = 0; i < MAX_PLY; i++) {
            killer[i][0] = -1;
            killer[i][1] = -1;
        }

        // 按盘面复杂度生成本步感知度和双方分值表。
        clarity = diff.clarityForComplexity(complexity());
        valsBlack = PatternAnalyzer.pointTable(GameConst.CHESS_BLACK, clarity, diff.decayLiveThree);
        valsWhite = PatternAnalyzer.pointTable(GameConst.CHESS_WHITE, clarity, diff.decayLiveThree);
        forkPerception = clarity;
        evaluator.clearCache();

        stopped = false;
        nodes = 0;

        int center = Board.index(Board.SIZE / 2, Board.SIZE / 2);
        if (board.stones == 0 && side == GameConst.CHESS_BLACK) {
            checkCancellation();
            stopReason = "opening_center";
            return center;
        }
        if (board.stones == 1 && side == GameConst.CHESS_WHITE
                && board.cells[center] == GameConst.CHESS_BLACK) {
            checkCancellation();
            // 在天元周围 5×5 区域的 24 个空点中等概率选点；不同对局允许重复。
            int offset = rng.nextInt(24);
            if (offset >= 12) offset++;
            checkCancellation();
            stopReason = "opening_random";
            return Board.index(Board.SIZE / 2 - 2 + offset / 5,
                    Board.SIZE / 2 - 2 + offset % 5);
        }

        int[] buf = moveBuf[0];
        int count = board.generateMoves(buf);
        if (count == 0) return -1;
        orderRoot(count);

        // 预选一个合法手，供搜索未完成任何深度时返回。
        int fallback = -1;
        for (int i = 0; i < count; i++) {
            if (!forbiddenForMover(buf[i])) {
                fallback = buf[i];
                break;
            }
        }
        if (fallback < 0) {
            for (int mv = 0; mv < Board.CELLS; mv++) {
                checkCancellation();
                if (legal(mv, side)) return mv;
            }
            return -1;
        }

        // 优先返回直接获胜的落子；否则封堵对手的五连点。
        for (int i = 0; i < count; i++) {
            int mv = buf[i];
            if (winning(mv, aiColor)) return mv;
        }
        for (int i = 0; i < count; i++) {
            int mv = buf[i];
            if (winning(mv, oppColor) && !forbiddenForMover(mv)) return mv;
        }

        // 先检查直接获胜和必须封堵的落子，再查询开局库；跳过越界或非法候选。
        List<Integer> bookMoves = openingBook.candidates(board.cells, side, ban, diff);
        int bookSize = bookMoves.size();
        int start = board.stones == 2 && side == GameConst.CHESS_BLACK && diff == Difficulty.MASTER && bookSize > 1
                ? rng.nextInt(bookSize) : 0;
        for (int i = 0; i < bookSize; i++) {
            checkCancellation();
            int mv = bookMoves.get((start + i) % bookSize);
            if (mv >= 0 && mv < Board.CELLS && legal(mv, side)) {
                stopReason = "opening_book";
                return mv;
            }
        }

        // 威胁搜索：按“到胜利的最少步数”选点，活四优先于更长的冲四连杀；
        // vcfPly=0 的难度完全不跑威胁搜索
        if (diff.vcfPly > 0) {
            int vcf = vcfRootMove();
            if (vcf >= 0) return vcf;
        }

        orderRoot(count);

        int bestMove = -1;
        for (int depth = 1; depth <= diff.maxDepth && !stop(); depth++) {
            int alpha = -INF;
            final int beta = INF;
            int iterBest = -INF;
            int iterMove = -1;
            boolean completed = true;

            for (int i = 0; i < count; i++) {
                if (stop()) { completed = false; break; }
                int mv = buf[i];
                if (forbiddenForMover(mv)) continue;
                board.make(mv, aiColor);
                int score;
                try {
                    if (fiveAt(mv, aiColor)) {
                        score = WIN - 1;
                    } else if (i == 0) {
                        score = -negamax(-beta, -alpha, depth - 1, 1);
                    } else {
                        // 窄窗搜索用于判断是否超过 alpha；超过时用全窗口重新搜索。
                        score = -negamax(-alpha - 1, -alpha, depth - 1, 1);
                        if (!stopped && score > alpha && score < beta) {
                            score = -negamax(-beta, -alpha, depth - 1, 1);
                        }
                    }
                } finally {
                    board.unmake(mv, aiColor);
                }

                if (stopped) {
                    completed = false;
                    break;
                }
                if (score > iterBest) {
                    iterBest = score;
                    iterMove = mv;
                }
                if (score > alpha) alpha = score;
            }

            if (!completed || iterMove < 0) break;

            bestMove = iterMove;
            lastDepth = depth;
            moveToFront(buf, count, iterMove);
            if (iterBest >= WIN - diff.maxDepth * 2) break;
        }

        return bestMove >= 0 ? bestMove : fallback;
    }

    // ============================================================
    // negamax + PVS
    // ============================================================
    private int negamax(int alpha, int beta, int depth, int ply) {
        if (stop()) return 0;
        nodes++;
        if (ply >= MAX_PLY - 1)
            return evaluator.evaluateCached(board.hash, board.cells, board.sideToMove, valsBlack, valsWhite);

        int color = board.sideToMove;
        long key = board.hash ^ (color == GameConst.CHESS_BLACK ? 0L : Board.SIDE_KEY);
        int ti = (int) (key & TT_MASK);
        int ttMv = -1;
        if (ttKey[ti] == key && key != 0) {
            ttMv = ttMove[ti];
            if (ttDepth[ti] >= depth) {
                int v = ttScore[ti];
                if (v > MATE) v -= ply;
                else if (v < -MATE) v += ply;
                byte f = ttFlag[ti];
                if (f == TT_EXACT) return v;
                if (f == TT_LOWER && v > alpha) alpha = v;
                else if (f == TT_UPPER && v < beta) beta = v;
                if (alpha >= beta) return v;
            }
        }

        if (depth <= 0) return quiescence(alpha, beta, ply);

        int alphaOrig = alpha, betaOrig = beta;
        int[] buf = moveBuf[ply];
        int count = tacticalMoves(ply, color);
        if (count < 0) return -WIN + ply + 1;
        if (count == 0) return board.stones == Board.CELLS ? 0 : -WIN + ply;
        orderMoves(ply, count, color, ttMv);

        int limit = forced[ply] ? count : diff.candidateCount;
        int expanded = 0, bestVal = -INF, bestMove = -1;
        boolean first = true;
        for (int i = 0; i < count && expanded < limit; i++) {
            if (stop()) return 0;
            int mv = buf[i];
            if (forbiddenForMover(mv)) continue;
            expanded++;
            board.make(mv, color);
            int score;
            try {
                if (fiveAt(mv, color)) {
                    score = WIN - ply;
                } else {
                    int nd = depth - 1;
                    // 到达叶子前，成四的落子额外搜索一层。
                    if (nd <= 0 && ply < 32 && PatternAnalyzer.createsFour(
                            board.cells, Board.xOf(mv), Board.yOf(mv), color, scratch)) nd = 1;
                    if (first) {
                        score = -negamax(-beta, -alpha, nd, ply + 1);
                    } else {
                        score = -negamax(-alpha - 1, -alpha, nd, ply + 1);
                        if (!stopped && score > alpha && score < beta)
                            score = -negamax(-beta, -alpha, nd, ply + 1);
                    }
                }
            } finally {
                board.unmake(mv, color);
            }
            if (stopped) return 0;
            if (score > bestVal) { bestVal = score; bestMove = mv; }
            if (score > alpha) alpha = score;
            if (alpha >= beta) {
                if (killer[ply][0] != mv) {
                    killer[ply][1] = killer[ply][0];
                    killer[ply][0] = mv;
                }
                history[mv] += depth * depth;
                break;
            }
            first = false;
        }
        if (bestMove < 0) {
            for (int mv = 0; mv < Board.CELLS; mv++) {
                if (stop()) return 0;
                if (legal(mv, color))
                    return evaluator.evaluateCached(board.hash, board.cells, color, valsBlack, valsWhite);
            }
            return -WIN + ply;
        }
        int store = bestVal;
        if (store > MATE) store += ply;
        else if (store < -MATE) store -= ply;
        byte flag = bestVal <= alphaOrig ? TT_UPPER : (bestVal >= betaOrig ? TT_LOWER : TT_EXACT);
        ttKey[ti] = key;
        ttDepth[ti] = depth;
        ttScore[ti] = store;
        ttMove[ti] = bestMove;
        ttFlag[ti] = flag;
        return bestVal;
    }

    private int quiescence(int alpha, int beta, int ply) {
        if (stop()) return 0;
        nodes++;
        if (ply >= MAX_PLY - 1) return evaluator.evaluateCached(board.hash, board.cells, board.sideToMove, valsBlack, valsWhite);

        int color = board.sideToMove;
        int[] buf = moveBuf[ply];
        int count = tacticalMoves(ply, color);
        if (count < 0) return -WIN + ply + 1;
        if (count == 0) return board.stones == Board.CELLS ? 0 : -WIN + ply;
        if (!forced[ply]) {
            int stand = evaluator.evaluateCached(board.hash, board.cells, color, valsBlack, valsWhite);
            if (stand >= beta) return stand;
            if (stand > alpha) alpha = stand;
        }
        orderMoves(ply, count, color, -1);

        int examined = 0;
        for (int i = 0; i < count && examined < 16; i++) {
            if (stop()) return 0;
            int mv = buf[i];
            if (forbiddenForMover(mv)) continue;
            int x = Board.xOf(mv), y = Board.yOf(mv);
            boolean win = winning(mv, color);
            boolean forcing = forced[ply] || win || PatternAnalyzer.createsFour(board.cells, x, y, color, scratch);
            if (!forcing) continue;
            examined++;
            board.make(mv, color);
            int score;
            try {
                if (win) {
                    score = WIN - ply;
                } else {
                    score = -quiescence(-beta, -alpha, ply + 1);
                }
            } finally {
                board.unmake(mv, color);
            }
            if (stopped) return 0;
            if (score > alpha) alpha = score;
            if (alpha >= beta) break;
        }
        return alpha;
    }

    // ============================================================
    // 走法排序
    // ============================================================
    private int pointScore(int mv, int color) {
        return (color == GameConst.CHESS_BLACK)
                ? PatternAnalyzer.pointScore(board.cells, mv, valsBlack, valsWhite, forkPerception)
                : PatternAnalyzer.pointScore(board.cells, mv, valsWhite, valsBlack, forkPerception);
    }

    private void orderRoot(int count) {
        int[] buf = moveBuf[0];
        int[] sc = scoreBuf[0];
        for (int i = 0; i < count; i++) {
            int mv = buf[i];
            sc[i] = pointScore(mv, aiColor);
        }
        insertionSort(buf, sc, count);
    }

    private void orderMoves(int ply, int count, int color, int ttMv) {
        int[] buf = moveBuf[ply];
        int[] sc = scoreBuf[ply];
        for (int i = 0; i < count; i++) {
            int mv = buf[i];
            int s = pointScore(mv, color);
            if (mv == ttMv) s += 100_000_000;
            else if (mv == killer[ply][0] || mv == killer[ply][1]) s += 1_000_000;
            s += history[mv];
            sc[i] = s;
        }
        insertionSort(buf, sc, count);
    }

    private static void insertionSort(int[] buf, int[] sc, int count) {
        for (int i = 1; i < count; i++) {
            int key = buf[i], ks = sc[i];
            int j = i - 1;
            while (j >= 0 && sc[j] < ks) {
                buf[j + 1] = buf[j];
                sc[j + 1] = sc[j];
                j--;
            }
            buf[j + 1] = key;
            sc[j + 1] = ks;
        }
    }

    private static void moveToFront(int[] buf, int count, int mv) {
        for (int i = 1; i < count; i++) {
            if (buf[i] == mv) {
                System.arraycopy(buf, 0, buf, 1, i);
                buf[0] = mv;
                return;
            }
        }
    }

    // ============================================================
    // 威胁搜索（VCF）：只走真四/成五，按“到胜利的最少手数”选点。
    //
    // 距离计数：通常为从该方落子前到获胜的双方总手数；禁手封堵按提前获胜计。
    //   - 落子即成五：1
    //   - 成活四/双四（两个五连点）：1 + 2（对手挡 + 我方五）
    //   - 成冲四（唯一五连点）：1 + 1 + 后续
    //   - 对手封堵点为黑禁手：1 + 1（提前获胜的距离标记）
    //
    // 强制手判定用“五连点计数”，而不是评估用的近似棋形分类，
    // 同时检查对手是否能直接获胜，避免把无法强制取胜的棋形当作杀棋。
    // ============================================================
    private int vcfRootMove() {
        int[] buf = moveBuf[0];
        int count = board.generateMoves(buf);
        orderRoot(count); // 同分候选的稳定顺序（按单点价值）
        int maxPly = Math.min(diff.vcfPly, MAX_PLY - 2);
        int bestMove = -1;
        int bestDist = INF_DIST;
        for (int i = 0; i < count; i++) {
            if (stop()) break;
            int mv = buf[i];
            if (forbiddenForMover(mv)) continue;
            board.make(mv, aiColor);
            int sub;
            try {
                sub = vcfAfterThreat(mv, aiColor, oppColor, maxPly - 1);
            } finally {
                board.unmake(mv, aiColor);
            }
            int dist = (sub >= INF_DIST) ? INF_DIST : 1 + sub;
            if (dist < bestDist) {
                bestDist = dist;
                bestMove = mv;
            }
            // 非成五的最快杀为 2（封堵点是黑禁手）或 3（活四），不可能更快
            if (bestDist <= 2) break;
        }
        return bestMove;
    }

    /**
     * color 落子后，从对手行棋前到 color 获胜的距离。
     * 已成五返回 0；未找到强制获胜路径返回 {@link #INF_DIST}。
     */
    private int vcfAfterThreat(int lastMv, int color, int opp, int depth) {
        if (stop()) return INF_DIST;
        nodes++;
        if (fiveAt(lastMv, color)) return 0;
        if (depth <= 0 || stopped) return INF_DIST;
        int[] buf = moveBuf[depth];
        int count = board.generateMoves(buf);
        int fiveCount = 0, fivePoint = -1;
        for (int i = 0; i < count; i++) {
            checkCancellation();
            if (winning(buf[i], color)) { fiveCount++; fivePoint = buf[i]; }
        }
        if (fiveCount == 0) return INF_DIST;
        for (int i = 0; i < count; i++) {
            checkCancellation();
            if (winning(buf[i], opp)) return INF_DIST;
        }
        if (fiveCount >= 2) return 2;
        if (banEnabled && opp == GameConst.CHESS_BLACK
                && PatternAnalyzer.isForbiddenForBlack(board.cells, Board.xOf(fivePoint), Board.yOf(fivePoint)))
            return 1;
        board.make(fivePoint, opp);
        int sub;
        try {
            sub = fiveAt(fivePoint, opp) ? INF_DIST : vcfAttackerDist(color, opp, depth - 1);
        } finally {
            board.unmake(fivePoint, opp);
        }
        return sub >= INF_DIST ? INF_DIST : 1 + sub;
    }

    private int vcfAttackerDist(int color, int opp, int depth) {
        if (depth <= 0 || stop()) return INF_DIST;
        nodes++;
        int[] buf = moveBuf[depth];
        int count = board.generateMoves(buf);
        int best = INF_DIST;
        for (int i = 0; i < count; i++) {
            checkCancellation();
            int mv = buf[i];
            if (banEnabled && color == GameConst.CHESS_BLACK
                    && PatternAnalyzer.isForbiddenForBlack(board.cells, Board.xOf(mv), Board.yOf(mv))) continue;
            board.make(mv, color);
            int sub;
            try {
                sub = vcfAfterThreat(mv, color, opp, depth - 1);
            } finally {
                board.unmake(mv, color);
            }
            int dist = sub >= INF_DIST ? INF_DIST : 1 + sub;
            if (dist < best) {
                best = dist;
                if (best <= 3) break;
            }
        }
        return best;
    }

    // ============================================================
    // 工具
    // ============================================================
    private boolean fiveAt(int mv, int color) {
        return PatternAnalyzer.fiveAt(board.cells, Board.xOf(mv), Board.yOf(mv), color);
    }

    private boolean forbiddenForMover(int mv) {
        return banEnabled && board.sideToMove == GameConst.CHESS_BLACK
                && PatternAnalyzer.isForbiddenForBlack(board.cells, Board.xOf(mv), Board.yOf(mv));
    }

    private boolean legal(int mv, int color) {
        return PatternAnalyzer.isLegalMove(board.cells, Board.xOf(mv), Board.yOf(mv), color, banEnabled);
    }

    private boolean winning(int mv, int color) {
        return PatternAnalyzer.isWinningMove(board.cells, Board.xOf(mv), Board.yOf(mv), color, banEnabled);
    }

    /**
     * 优先返回直接获胜或必须封堵的落子；负数表示无法解除立即威胁。
     * 无立即威胁时返回邻域候选，由后续搜索过滤禁手；强制分支不受普通候选数限制。
     */
    private int tacticalMoves(int ply, int color) {
        int[] buf = moveBuf[ply];
        int count = board.generateMoves(buf);
        forced[ply] = false;
        int threat = -1, threats = 0;
        for (int i = 0; i < count; i++) {
            checkCancellation();
            if (winning(buf[i], color)) {
                buf[0] = buf[i]; forced[ply] = true; return 1;
            }
            if (winning(buf[i], other(color))) { threat = buf[i]; threats++; }
        }
        if (threats > 1 || (threats == 1 && !legal(threat, color))) return -1;
        if (threats == 1) { buf[0] = threat; forced[ply] = true; return 1; }
        return count;
    }

    private double complexity() {
        int[] black = PatternAnalyzer.pointTable(GameConst.CHESS_BLACK, 100);
        int[] white = PatternAnalyzer.pointTable(GameConst.CHESS_WHITE, 100);
        int[] buf = moveBuf[0], scores = scoreBuf[0];
        int count = board.generateMoves(buf), max = 0, threats = 0;
        for (int i = 0; i < count; i++) {
            checkCancellation();
            int mv = buf[i], x = Board.xOf(mv), y = Board.yOf(mv);
            scores[i] = PatternAnalyzer.pointScore(board.cells, mv, black, white, 100);
            max = Math.max(max, scores[i]);
            boolean active = false;
            for (int color = 1; color <= 2; color++) {
                for (int d = 0; d < 4; d++) {
                    int type = PatternAnalyzer.classifyAt(board.cells, x, y, color, PatternAnalyzer.DX[d], PatternAnalyzer.DY[d]);
                    if (type == PatternAnalyzer.LIVE_THREE || type == PatternAnalyzer.JUMP_LIVE_THREE
                            || type == PatternAnalyzer.FOUR || type == PatternAnalyzer.OPEN_FOUR) active = true;
                }
            }
            if (active) threats++;
        }
        int nearBest = 0;
        if (max > 0) for (int i = 0; i < count; i++) if (scores[i] >= max * .8) nearBest++;
        return .5 * Math.max(0, Math.min(15, nearBest - 1)) / 15.0 + .5 * Math.min(8, threats) / 8.0;
    }

    private static int other(int color) {
        return color == GameConst.CHESS_BLACK ? GameConst.CHESS_WHITE : GameConst.CHESS_BLACK;
    }
}
