package com.efun.gobang.ai;

import com.efun.gobang.constant.GameConst;

import java.util.List;

/** 测试用棋盘构造工具。 */
final class TestBoards {

    private TestBoards() {}

    static byte[] cells(List<int[]> black, List<int[]> white) {
        byte[] cells = new byte[Board.CELLS];
        for (int[] p : black) cells[Board.index(p[0], p[1])] = GameConst.CHESS_BLACK;
        for (int[] p : white) cells[Board.index(p[0], p[1])] = GameConst.CHESS_WHITE;
        return cells;
    }

    static int[][] chess(List<int[]> black, List<int[]> white) {
        int[][] c = new int[15][15];
        for (int[] p : black) c[p[0]][p[1]] = GameConst.CHESS_BLACK;
        for (int[] p : white) c[p[0]][p[1]] = GameConst.CHESS_WHITE;
        return c;
    }

    static int[] p(int x, int y) {
        return new int[]{x, y};
    }
}
