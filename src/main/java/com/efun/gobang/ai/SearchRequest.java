package com.efun.gobang.ai;

import com.efun.gobang.constant.GameConst;


/** 不可变的搜索输入；创建时复制整个棋盘，搜索线程不得读取实时棋局。 */
public final class SearchRequest {
    private final int[][] board;
    private final long revision;
    private final int side;
    private final Difficulty difficulty;
    private final boolean banEnabled;
    private final int mode;

    public SearchRequest(int[][] board, long revision, int side,
                         Difficulty difficulty, boolean banEnabled, int mode) {
        if (board == null || board.length != 15) {
            throw new IllegalArgumentException("棋盘必须为15x15");
        }
        this.board = new int[15][15];
        for (int x = 0; x < 15; x++) {
            if (board[x] == null || board[x].length != 15) {
                throw new IllegalArgumentException("棋盘必须为15x15");
            }
            System.arraycopy(board[x], 0, this.board[x], 0, 15);
        }
        this.revision = revision;
        this.side = side;
        this.difficulty = difficulty == null ? Difficulty.AMATEUR : difficulty;
        this.banEnabled = banEnabled;
        this.mode = mode;
    }

    public int[][] getBoard() {
        int[][] copy = new int[15][15];
        for (int x = 0; x < 15; x++) System.arraycopy(board[x], 0, copy[x], 0, 15);
        return copy;
    }

    /** 包内搜索使用的副本，调用方仍不能修改请求内存。 */
    int[][] boardCopy() { return getBoard(); }
    public long getRevision() { return revision; }
    public int getSide() { return side; }
    public Difficulty getDifficulty() { return difficulty; }
    public boolean isBanEnabled() { return banEnabled; }
    public int getMode() { return mode; }

    public boolean isAiTurn() {
        return mode == GameConst.MODE_AI;
    }

    public int stoneCount() {
        int count = 0;
        for (int[] row : board) for (int cell : row) if (cell != GameConst.CHESS_NULL) count++;
        return count;
    }

    public boolean isFull() { return stoneCount() == 15 * 15; }
}
