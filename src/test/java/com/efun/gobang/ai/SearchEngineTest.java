package com.efun.gobang.ai;

import static com.efun.gobang.ai.TestBoards.chess;
import static com.efun.gobang.ai.TestBoards.p;
import static org.junit.Assert.assertTrue;

import com.efun.gobang.constant.GameConst;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

public class SearchEngineTest {

    private static boolean isAny(int mv, int[]... pts) {
        int x = Board.xOf(mv), y = Board.yOf(mv);
        for (int[] q : pts) {
            if (q[0] == x && q[1] == y) return true;
        }
        return false;
    }

    @Test
    public void takesImmediateWin() {
        int[][] c = chess(Collections.emptyList(),
                Arrays.asList(p(3, 7), p(4, 7), p(5, 7), p(6, 7)));
        int mv = new SearchEngine().search(c, GameConst.CHESS_WHITE, Difficulty.AMATEUR, false);
        assertTrue(mv >= 0);
        assertTrue(isAny(mv, p(2, 7), p(7, 7)));
    }

    @Test
    public void blocksOpponentFour() {
        int[][] c = chess(Arrays.asList(p(3, 7), p(4, 7), p(5, 7), p(6, 7)),
                Collections.emptyList());
        int mv = new SearchEngine().search(c, GameConst.CHESS_WHITE, Difficulty.AMATEUR, false);
        assertTrue(mv >= 0);
        assertTrue(isAny(mv, p(2, 7), p(7, 7)));
    }

    @Test
    public void blocksLiveThree() {
        int[][] c = chess(Arrays.asList(p(5, 7), p(6, 7), p(7, 7)), Collections.emptyList());
        int mv = new SearchEngine().search(c, GameConst.CHESS_WHITE, Difficulty.AMATEUR, false);
        assertTrue(mv >= 0);
        assertTrue(isAny(mv, p(4, 7), p(8, 7)));
    }
}
