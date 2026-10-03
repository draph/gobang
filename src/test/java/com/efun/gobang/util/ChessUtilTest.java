package com.efun.gobang.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.efun.gobang.constant.GameConst;

import java.awt.Point;
import java.util.List;

import org.junit.Test;

public class ChessUtilTest {

    @Test
    public void findHorizontalLineOrderedFromOneEnd() {
        int[][] b = newBoard();
        for (int x = 3; x <= 7; x++) {
            b[x][5] = GameConst.CHESS_BLACK;
        }
        List<Point> line = ChessUtil.findWinLine(b, 5, 5, GameConst.CHESS_BLACK);
        assertEquals(5, line.size());
        for (int i = 0; i < line.size(); i++) {
            assertEquals(new Point(3 + i, 5), line.get(i));
        }
    }

    @Test
    public void findVerticalLine() {
        int[][] b = newBoard();
        for (int y = 2; y <= 6; y++) {
            b[8][y] = GameConst.CHESS_WHITE;
        }
        List<Point> line = ChessUtil.findWinLine(b, 8, 6, GameConst.CHESS_WHITE);
        assertEquals(5, line.size());
        assertEquals(new Point(8, 2), line.get(0));
        assertEquals(new Point(8, 6), line.get(4));
    }

    @Test
    public void findBothDiagonalDirections() {
        int[][] b = newBoard();
        for (int i = 0; i < 5; i++) {
            b[3 + i][3 + i] = GameConst.CHESS_BLACK;
        }
        List<Point> down = ChessUtil.findWinLine(b, 5, 5, GameConst.CHESS_BLACK);
        assertEquals(5, down.size());
        assertEquals(new Point(3, 3), down.get(0));
        assertEquals(new Point(7, 7), down.get(4));

        int[][] c = newBoard();
        for (int i = 0; i < 5; i++) {
            c[3 + i][11 - i] = GameConst.CHESS_BLACK;
        }
        List<Point> up = ChessUtil.findWinLine(c, 5, 9, GameConst.CHESS_BLACK);
        assertEquals(5, up.size());
        assertEquals(new Point(3, 11), up.get(0));
        assertEquals(new Point(7, 7), up.get(4));
    }

    @Test
    public void overlineHighlightsWholeRun() {
        int[][] b = newBoard();
        for (int x = 2; x <= 7; x++) {
            b[x][9] = GameConst.CHESS_BLACK;
        }
        List<Point> line = ChessUtil.findWinLine(b, 4, 9, GameConst.CHESS_BLACK);
        assertEquals(6, line.size());
        assertEquals(new Point(2, 9), line.get(0));
        assertEquals(new Point(7, 9), line.get(5));
    }

    @Test
    public void fourInRowIsNotWin() {
        int[][] b = newBoard();
        for (int x = 3; x <= 6; x++) {
            b[x][5] = GameConst.CHESS_BLACK;
        }
        assertNull(ChessUtil.findWinLine(b, 5, 5, GameConst.CHESS_BLACK));
    }

    @Test
    public void lineMustContainGivenPointAndColor() {
        int[][] b = newBoard();
        for (int x = 3; x <= 7; x++) {
            b[x][5] = GameConst.CHESS_BLACK;
        }
        assertNull(ChessUtil.findWinLine(b, 9, 5, GameConst.CHESS_BLACK));
        assertNull(ChessUtil.findWinLine(b, 5, 5, GameConst.CHESS_WHITE));
        assertNull(ChessUtil.findWinLine(null, 5, 5, GameConst.CHESS_BLACK));
    }

    private static int[][] newBoard() {
        return new int[15][15];
    }
}
