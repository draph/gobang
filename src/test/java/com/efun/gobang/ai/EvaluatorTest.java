package com.efun.gobang.ai;

import static com.efun.gobang.ai.TestBoards.cells;
import static com.efun.gobang.ai.TestBoards.p;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.efun.gobang.constant.GameConst;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

public class EvaluatorTest {

    @Test
    public void emptyBoardIsBalanced() {
        byte[] empty = new byte[Board.CELLS];
        assertEquals(0, Evaluator.evaluate(empty, GameConst.CHESS_BLACK));
        assertEquals(0, Evaluator.evaluate(empty, GameConst.CHESS_WHITE));
    }

    @Test
    public void threeInARowGivesAdvantageToOwner() {
        byte[] b = cells(Arrays.asList(p(5, 7), p(6, 7), p(7, 7)), Collections.emptyList());
        int forBlack = Evaluator.evaluate(b, GameConst.CHESS_BLACK);
        int forWhite = Evaluator.evaluate(b, GameConst.CHESS_WHITE);
        assertTrue("黑方应占优", forBlack > 0);
        assertEquals(-forBlack, forWhite);
    }

    @Test
    public void evaluationIsColorSymmetric() {
        byte[] blackThree = cells(Arrays.asList(p(5, 7), p(6, 7), p(7, 7)), Collections.emptyList());
        byte[] whiteThree = cells(Collections.emptyList(), Arrays.asList(p(5, 7), p(6, 7), p(7, 7)));
        assertEquals(Evaluator.evaluate(blackThree, GameConst.CHESS_BLACK),
                Evaluator.evaluate(whiteThree, GameConst.CHESS_WHITE));
        assertEquals(-Evaluator.evaluate(blackThree, GameConst.CHESS_BLACK),
                Evaluator.evaluate(whiteThree, GameConst.CHESS_BLACK));
    }
}
