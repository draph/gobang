package com.efun.gobang.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.efun.gobang.constant.GameConst;

import org.junit.Test;

/**
 * 获胜手选择：必须优先“即时活四（两个五连点）”，而不是先搜到的更长冲四连杀。
 * 长线会给黑方额外的防守落子，可能破掉活四或让黑方反先，因此按“最少手数”取胜。
 */
public class MateSelectionTest {

    /** 视觉坐标（列 A=0..O=14，行 1..15）转搜索索引。 */
    private static int idx(int col, int visualRow) {
        return (15 - visualRow) * 15 + col;
    }

    /** 实际对局局面（21 手 K8、22 手 L8）：白方 28 手应走 L9 一步活四。 */
    @Test
    public void gamePositionSelectsImmediateLiveFour() {
        int[][] moves = {
                {6, 8, 1}, {6, 9, 2}, {8, 9, 1}, {8, 8, 2}, {9, 8, 1}, {9, 7, 2}, {6, 10, 1}, {7, 10, 2},
                {6, 7, 1}, {9, 10, 2}, {5, 6, 1}, {4, 5, 2}, {8, 7, 1}, {11, 10, 2}, {7, 6, 1}, {10, 10, 2},
                {8, 10, 1}, {10, 9, 2}, {6, 5, 1}, {5, 4, 2}, {10, 8, 1}, {11, 8, 2}, {8, 11, 1}, {11, 11, 2},
                {8, 12, 1}, {8, 13, 2}, {9, 9, 1}
        };
        int[][] chess = new int[15][15];
        for (int[] m : moves) chess[15 - m[1]][m[0]] = m[2];

        int mv = new SearchEngine().search(chess, GameConst.CHESS_WHITE, Difficulty.AMATEUR, true);
        assertEquals("应走 L9（一步活四）", idx(11, 9), mv);
        assertNotEquals("不应走慢一步的 M10", idx(12, 10), mv);
    }

    /** 同时存在“L9 活四”与“M10 冲四”时，必须选活四。 */
    @Test
    public void liveFourPreferredOverSlowerRushFour() {
        int[][] chess = new int[15][15];
        chess[15 - 8][11] = GameConst.CHESS_WHITE;   // L8
        chess[15 - 10][11] = GameConst.CHESS_WHITE;  // L10
        chess[15 - 11][11] = GameConst.CHESS_WHITE;  // L11
        chess[15 - 10][9] = GameConst.CHESS_WHITE;   // J10
        chess[15 - 10][10] = GameConst.CHESS_WHITE;  // K10
        chess[15 - 10][8] = GameConst.CHESS_BLACK;   // I10

        int mv = new SearchEngine().search(chess, GameConst.CHESS_WHITE, Difficulty.AMATEUR, true);
        assertEquals("应走 L9", idx(11, 9), mv);

        // 校验 L9 落子后确实有两个五连点（活四）
        byte[] cells = new byte[225];
        for (int i = 0; i < 15; i++) {
            for (int j = 0; j < 15; j++) cells[i * 15 + j] = (byte) chess[i][j];
        }
        cells[mv] = (byte) GameConst.CHESS_WHITE;
        int fivePoints = 0;
        for (int i = 0; i < 225; i++) {
            if (cells[i] == 0 && PatternAnalyzer.fiveAt(cells, Board.xOf(i), Board.yOf(i), GameConst.CHESS_WHITE)) {
                fivePoints++;
            }
        }
        assertTrue("L9 应形成活四（两个五连点），实际 " + fivePoints, fivePoints >= 2);
    }
}
