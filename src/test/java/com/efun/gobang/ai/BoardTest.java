package com.efun.gobang.ai;

import static com.efun.gobang.ai.TestBoards.cells;
import static com.efun.gobang.ai.TestBoards.chess;
import static com.efun.gobang.ai.TestBoards.p;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.efun.gobang.constant.GameConst;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

public class BoardTest {

    @Test
    public void makeUnmakeRestoresState() {
        int[][] c = chess(Arrays.asList(p(7, 7)), Arrays.asList(p(8, 8)));
        Board b = new Board();
        b.syncFrom(c, GameConst.CHESS_BLACK);
        long hash = b.hash;
        int stones = b.stones;

        int[] buf = new int[Board.CELLS];
        int count = b.generateMoves(buf);
        int mv = buf[0];
        b.make(mv, GameConst.CHESS_BLACK);
        assertNotEquals(hash, b.hash);
        assertEquals(stones + 1, b.stones);
        assertEquals(GameConst.CHESS_WHITE, b.sideToMove);

        b.unmake(mv, GameConst.CHESS_BLACK);
        assertEquals(hash, b.hash);
        assertEquals(stones, b.stones);
        assertEquals(GameConst.CHESS_BLACK, b.sideToMove);
        assertEquals(count, b.generateMoves(buf));
    }

    @Test
    public void candidatesAreNearExistingStones() {
        int[][] c = chess(Arrays.asList(p(7, 7)), Collections.emptyList());
        Board b = new Board();
        b.syncFrom(c, GameConst.CHESS_BLACK);

        int[] buf = new int[Board.CELLS];
        int count = b.generateMoves(buf);
        // 5x5 邻域内除中心外共 24 个空点
        assertEquals(24, count);

        boolean hasNear = false, hasFar = false, hasCenter = false;
        for (int i = 0; i < count; i++) {
            int idx = buf[i];
            int x = Board.xOf(idx), y = Board.yOf(idx);
            if (x == 6 && y == 7) hasNear = true;
            if (x == 0 && y == 0) hasFar = true;
            if (x == 7 && y == 7) hasCenter = true;
        }
        assertTrue(hasNear);
        assertFalse(hasFar);
        assertFalse(hasCenter);
    }

    @Test
    public void emptyBoardGeneratesCenter() {
        Board b = new Board();
        int[] buf = new int[Board.CELLS];
        int count = b.generateMoves(buf);
        assertEquals(1, count);
        assertEquals(Board.index(7, 7), buf[0]);
    }
}
