package com.efun.gobang.ai;

import com.efun.gobang.constant.GameConst;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

/** AI 必须封堵对手的活三威胁。 */
public class AiBlockTest {

    private static int[][] position() {
        int[][] chess = new int[15][15];
        chess[7][7] = GameConst.CHESS_BLACK;
        chess[6][8] = GameConst.CHESS_BLACK;
        chess[5][9] = GameConst.CHESS_BLACK;
        chess[6][7] = GameConst.CHESS_WHITE;
        chess[7][8] = GameConst.CHESS_WHITE;
        return chess;
    }

    private static boolean isBlock(int x, int y) {
        return (x == 8 && y == 6) || (x == 4 && y == 10);
    }

    @Test
    public void searchPicksBlockMove() {
        SearchEngine engine = new SearchEngine();
        int mv = engine.search(position(), GameConst.CHESS_WHITE, Difficulty.AMATEUR, false);
        assertTrue("搜索最优手应为堵点", isBlock(Board.xOf(mv), Board.yOf(mv)));
    }

}
