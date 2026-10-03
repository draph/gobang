package com.efun.gobang.ai;

import com.efun.gobang.constant.GameConst;

/**
 * 搜索专用棋盘：一维 {@code byte[225]} + 增量 Zobrist + 增量邻域计数。
 *
 * <p>搜索期间只操作本对象，不动共享的 {@link com.efun.gobang.record.ChessRecord}，
 * 搜索结束后由调用方把选中的落子交给 {@code ChessCtrl} 落到真实棋盘。</p>
 *
 * <p>索引 {@code idx = x * 15 + y}，与 {@code ChessRecord.CHESS[x][y]} 一致。</p>
 */
public final class Board {

    public static final int SIZE = 15;
    public static final int CELLS = SIZE * SIZE;
    /** 候选点范围：距离任意已有棋子不超过 2 格。 */
    public static final int NEAR_RANGE = 2;

    static final long[][] ZOBRIST = new long[CELLS][3];
    static final long SIDE_KEY;
    static {
        java.util.Random rnd = new java.util.Random(0x5DEECE66DL);
        for (int i = 0; i < CELLS; i++) {
            for (int c = 0; c < 3; c++) ZOBRIST[i][c] = rnd.nextLong();
        }
        SIDE_KEY = rnd.nextLong();
    }

    final byte[] cells = new byte[CELLS];
    private final short[] near = new short[CELLS];
    long hash;
    int sideToMove = GameConst.CHESS_BLACK;
    int stones;

    public static int index(int x, int y) {
        return x * SIZE + y;
    }

    public static int xOf(int idx) {
        return idx / SIZE;
    }

    public static int yOf(int idx) {
        return idx % SIZE;
    }

    /** 从真实棋盘同步初始状态。 */
    void syncFrom(int[][] chess, int side) {
        java.util.Arrays.fill(cells, (byte) 0);
        java.util.Arrays.fill(near, (short) 0);
        hash = 0L;
        stones = 0;
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                int v = chess[x][y];
                if (v != GameConst.CHESS_NULL) {
                    int idx = index(x, y);
                    cells[idx] = (byte) v;
                    hash ^= ZOBRIST[idx][v];
                    stones++;
                    bumpNear(idx, (short) 1);
                }
            }
        }
        sideToMove = side;
    }

    /** 仅搜索线程调用：idx 必须为空；每次试走都须以同一坐标、颜色配对撤销。
     * cells、hash、stones、near 和 sideToMove 必须一起恢复，不能只清空棋子。
     */
    void make(int idx, int color) {
        cells[idx] = (byte) color;
        hash ^= ZOBRIST[idx][color];
        stones++;
        bumpNear(idx, (short) 1);
        sideToMove = (color == GameConst.CHESS_BLACK) ? GameConst.CHESS_WHITE : GameConst.CHESS_BLACK;
    }

    void unmake(int idx, int color) {
        cells[idx] = (byte) 0;
        hash ^= ZOBRIST[idx][color];
        stones--;
        bumpNear(idx, (short) -1);
        sideToMove = color;
    }

    private void bumpNear(int idx, short delta) {
        int x = idx / SIZE, y = idx % SIZE;
        for (int dx = -NEAR_RANGE; dx <= NEAR_RANGE; dx++) {
            int nx = x + dx;
            if (nx < 0 || nx >= SIZE) continue;
            for (int dy = -NEAR_RANGE; dy <= NEAR_RANGE; dy++) {
                if (dx == 0 && dy == 0) continue;
                int ny = y + dy;
                if (ny < 0 || ny >= SIZE) continue;
                near[nx * SIZE + ny] += delta;
            }
        }
    }

    /**
     * 生成候选落子：所有距离已有棋子 &le; {@value #NEAR_RANGE} 格的空点。
     *
     * @param out 调用方提供的缓冲，长度须为 {@link #CELLS}
     * @return 候选个数
     */
    int generateMoves(int[] out) {
        if (stones == 0) {
            out[0] = index(SIZE / 2, SIZE / 2);
            return 1;
        }
        int count = 0;
        for (int i = 0; i < CELLS; i++) {
            if (cells[i] == 0 && near[i] > 0) out[count++] = i;
        }
        return count;
    }
}
