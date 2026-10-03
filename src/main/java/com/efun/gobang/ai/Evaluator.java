package com.efun.gobang.ai;

import com.efun.gobang.constant.GameConst;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 静态局面评估：沿长度至少为 5 的行、列和对角线，分别累加双方的窗口分值。
 *
 * <p>分值来自 {@link PatternAnalyzer#pointTable(int, int)}，随难度感知度变化：
 * 部分棋形的分值随感知度线性衰减；四、五和长连不衰减，直线活三仅在新手档衰减。
 * 评估缓存以 zobrist 为键，值表可能随每步局面变化，因此每步搜索开始时清空。</p>
 */
public final class Evaluator {

    private static final int CLAMP = 200_000_000;

    // 评估缓存：键为 zobrist，值为“黑方价值 - 白方价值”（与行棋方无关）
    private static final int EVAL_BITS = 19;
    private static final int EVAL_SIZE = 1 << EVAL_BITS;
    private static final int EVAL_MASK = EVAL_SIZE - 1;
    private final long[] evalKey = new long[EVAL_SIZE];
    private final int[] evalDiff = new int[EVAL_SIZE];

    /** 所有长度 &ge;5 的行、列和两个方向的对角线。 */
    private static final int[][] LINES = buildLines();

    /** 全感知（大师档）值表，供不关心难度的调用方使用。 */
    private static final int[] FULL_BLACK = PatternAnalyzer.pointTable(GameConst.CHESS_BLACK, 100);
    private static final int[] FULL_WHITE = PatternAnalyzer.pointTable(GameConst.CHESS_WHITE, 100);

    public Evaluator() {}

    /** 每步搜索开始时调用，清除上一步使用的缓存，避免复用不同感知度下的分值。 */
    public void clearCache() {
        Arrays.fill(evalKey, 0L);
    }

    private static int[][] buildLines() {
        List<int[]> list = new ArrayList<>();
        for (int x = 0; x < Board.SIZE; x++) addLine(list, collect(x, 0, 0, 1));
        for (int y = 0; y < Board.SIZE; y++) addLine(list, collect(0, y, 1, 0));
        for (int x = 0; x < Board.SIZE; x++) addLine(list, collect(x, 0, 1, 1));
        for (int y = 1; y < Board.SIZE; y++) addLine(list, collect(0, y, 1, 1));
        for (int x = 0; x < Board.SIZE; x++) addLine(list, collect(x, Board.SIZE - 1, 1, -1));
        for (int y = 0; y < Board.SIZE - 1; y++) addLine(list, collect(0, y, 1, -1));
        return list.toArray(new int[0][]);
    }

    private static int[] collect(int x, int y, int dx, int dy) {
        List<Integer> cells = new ArrayList<>();
        while (x >= 0 && x < Board.SIZE && y >= 0 && y < Board.SIZE) {
            cells.add(Board.index(x, y));
            x += dx;
            y += dy;
        }
        int[] arr = new int[cells.size()];
        for (int i = 0; i < arr.length; i++) arr[i] = cells.get(i);
        return arr;
    }

    private static void addLine(List<int[]> list, int[] line) {
        if (line.length >= 5) list.add(line);
    }

    /** 整盘某一方在当前值表下的棋形价值总和。 */
    static long potential(byte[] cells, int[] vals) {
        long total = 0;
        for (int[] line : LINES) {
            int n = line.length;
            int code = 0;
            for (int j = 0; j < 9; j++) {
                int li = j - 4;
                int v = (li < 0 || li >= n) ? 3 : cells[line[li]];
                code |= v << (2 * j);
            }
            total += vals[code] & PatternAnalyzer.VALUE_MASK;
            for (int p = 1; p < n; p++) {
                int ni = p + 4;
                int v = (ni < n) ? cells[line[ni]] : 3;
                code = (code >>> 2) | (v << 16);
                total += vals[code] & PatternAnalyzer.VALUE_MASK;
            }
        }
        return total;
    }

    /**
     * 从当前行棋方视角评估局面（默认全感知值表）。
     */
    public static int evaluate(byte[] cells, int sideToMove) {
        int diff = computeDiff(cells, FULL_BLACK, FULL_WHITE);
        return sideToMove == GameConst.CHESS_BLACK ? diff : -diff;
    }

    /** 带缓存与难度值表的评估；{@code hash} 为盘面 zobrist（传 0 表示不缓存）。 */
    public int evaluateCached(long hash, byte[] cells, int sideToMove,
                              int[] valsBlack, int[] valsWhite) {
        int diff;
        if (hash != 0) {
            int i = (int) (hash & EVAL_MASK);
            if (evalKey[i] == hash) {
                diff = evalDiff[i];
                return sideToMove == GameConst.CHESS_BLACK ? diff : -diff;
            }
            diff = computeDiff(cells, valsBlack, valsWhite);
            evalKey[i] = hash;
            evalDiff[i] = diff;
        } else {
            diff = computeDiff(cells, valsBlack, valsWhite);
        }
        return sideToMove == GameConst.CHESS_BLACK ? diff : -diff;
    }

    private static int computeDiff(byte[] cells, int[] valsBlack, int[] valsWhite) {
        long diff = potential(cells, valsBlack) - potential(cells, valsWhite);
        if (diff > CLAMP) diff = CLAMP;
        else if (diff < -CLAMP) diff = -CLAMP;
        return (int) diff;
    }
}
