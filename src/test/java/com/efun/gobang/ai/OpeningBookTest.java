package com.efun.gobang.ai;

import com.efun.gobang.constant.GameConst;
import com.efun.gobang.util.ChessUtil;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.Assert.*;

public class OpeningBookTest {
    private final OpeningBook book = OpeningBook.load("/ai/opening-book-test.tsv");

    private static byte[] cells(int... moves) {
        byte[] cells = new byte[Board.CELLS];
        for (int i = 0; i < moves.length; i++) cells[moves[i]] = (byte) (i % 2 == 0 ? 1 : 2);
        return cells;
    }

    private static int at(int x, int y) { return Board.index(x, y); }

    private static int display(String coordinate) {
        int[] xy = ChessUtil.coordinateConvert(coordinate.replaceFirst("([A-O])", "$1,"));
        return at(xy[0], xy[1]);
    }

    private static byte[] position(String sequence) {
        return cells(Arrays.stream(sequence.split(" ")).mapToInt(OpeningBookTest::display).toArray());
    }

    private static int[][] grid(byte[] cells) {
        int[][] result = new int[15][15];
        for (int i = 0; i < cells.length; i++) result[Board.xOf(i)][Board.yOf(i)] = cells[i];
        return result;
    }

    @Test public void productionCoordinatesAndDifficulty() {
        assertEquals(at(7, 7), display("H8"));
        assertEquals(at(6, 7), display("H9"));
        assertEquals(at(6, 8), display("I9"));
        assertEquals(at(8, 8), display("I7"));
        OpeningBook production = OpeningBook.defaultBook();
        for (boolean ban : new boolean[]{true, false}) {
            assertEquals(List.of(display("H8")), production.candidates(cells(), 1, ban, Difficulty.PROFESSIONAL));
            assertEquals(List.of(display("H8")), production.candidates(cells(), 1, ban, Difficulty.MASTER));
            for (Difficulty difficulty : new Difficulty[]{Difficulty.BEGINNER, Difficulty.AMATEUR}) {
                assertTrue(production.candidates(cells(), 1, ban, difficulty).isEmpty());
            }
            assertProductionEntry(production, ban, "H9", "I9");
            assertProductionEntry(production, ban, "I9", "I7");
        }
    }

    private static void assertProductionEntry(OpeningBook production, boolean ban, String white2, String black3) {
        byte[] entrance = cells(display("H8"), display(white2));
        for (Difficulty difficulty : new Difficulty[]{Difficulty.PROFESSIONAL, Difficulty.MASTER}) {
            assertTrue(production.candidates(entrance, 1, ban, difficulty).contains(display(black3)));
        }
        for (Difficulty difficulty : new Difficulty[]{Difficulty.BEGINNER, Difficulty.AMATEUR}) {
            assertTrue(production.candidates(entrance, 1, ban, difficulty).isEmpty());
        }
        assertTrue(production.candidates(cells(display("H8"), display(white2), display(black3)),
                2, ban, Difficulty.MASTER).isEmpty());
    }

    @Test public void productionSymmetryAndNonstandardWhiteReply() {
        OpeningBook production = OpeningBook.defaultBook();
        int center = display("H8");
        int kagetsuRotation = 1;
        assertTrue(production.candidates(cells(center, OpeningBook.transform(display("H9"), kagetsuRotation)),
                1, true, Difficulty.PROFESSIONAL).contains(OpeningBook.transform(display("I9"), kagetsuRotation)));
        int hogetsuReflection = 4;
        assertTrue(production.candidates(cells(center, OpeningBook.transform(display("I9"), hogetsuReflection)),
                1, false, Difficulty.MASTER).contains(OpeningBook.transform(display("I7"), hogetsuReflection)));
        assertTrue(production.candidates(cells(center, display("H10")), 1, true, Difficulty.MASTER).isEmpty());
        assertTrue(production.candidates(cells(center, display("H10")), 1, false, Difficulty.MASTER).isEmpty());
    }

    @Test public void professionalKeepsPreferredThirdMoveAndMasterVariesIt() {
        OpeningBook production = OpeningBook.defaultBook();
        SearchEngine engine = new SearchEngine(new Random(1));
        for (boolean ban : new boolean[]{true, false}) {
            for (String white2 : List.of("H9", "I9")) {
                byte[] entrance = position("H8 " + white2);
                int[][] board = grid(entrance);
                assertEquals(display(white2.equals("H9") ? "I9" : "I7"),
                        engine.search(board, 1, Difficulty.PROFESSIONAL, ban, () -> false, 100, 0));
                assertEquals("opening_book", engine.getStopReason());
                List<Integer> candidates = production.candidates(entrance, 1, ban, Difficulty.MASTER);
                Set<Integer> played = new HashSet<>();
                for (int i = 0; i < 24; i++) {
                    int move = engine.search(board, 1, Difficulty.MASTER, ban, () -> false, 100, 0);
                    assertTrue(candidates.contains(move));
                    assertEquals("opening_book", engine.getStopReason());
                    played.add(move);
                }
                assertTrue(played.size() > 2);
            }
        }
    }

    @Test public void productionSearchUsesWinningFifthsAndKeepsBookOrder() {
        SearchEngine engine = new SearchEngine(new Random(1));
        String[][] samples = {
                {"H8 H9 H10 I9", "G9"},   // D1 寒星
                {"H8 H9 I10 I9", "J9"},   // D2 溪月，经 I2 峡月转置
                {"H8 H9 I9 I8", "J7"},    // D4 花月
                {"H8 H9 I8 J8", "I7"},    // D6 雨月，经 I6 云月转置
                {"H8 H9 I7 I9", "G9"},    // D9 丘月
                {"H8 I9 J7 H9", "I7"},    // I4 水月
                {"H8 I9 J6 H9", "I7"},    // I5 流星
                {"H8 I9 I7 G9", "J7"},    // I7 浦月
                {"H8 I9 H6 H9", "G9"}     // I10 明星
        };
        for (boolean ban : new boolean[]{true, false}) {
            for (Difficulty difficulty : new Difficulty[]{Difficulty.PROFESSIONAL, Difficulty.MASTER}) {
                for (String[] sample : samples) {
                    assertEquals(sample[0], display(sample[1]), engine.search(grid(position(sample[0])),
                            1, difficulty, ban, () -> false, 100, 0));
                    assertEquals("opening_book", engine.getStopReason());
                }
            }
        }
        assertTrue(OpeningBook.defaultBook().candidates(position("H8 H9 J10 I9"),
                1, true, Difficulty.MASTER).isEmpty()); // D3a 的黑五图中没有必胜着。
    }

    @Test public void productionWhiteResponsesUseForbiddenRules() {
        SearchEngine engine = new SearchEngine(new Random(1));
        String[][] samples = {
                {"H8 H9 J6", "G8"},         // D13 游星白四
                {"H8 I9 F6", "I10"},        // I13 彗星白四
                {"H8 I9 F6 I10 H6", "H9"},  // I13 彗星白六
                {"H8 I9 J10 H10 G9", "J8"}  // I1 长星白六
        };
        for (String[] sample : samples) {
            byte[] cells = position(sample[0]);
            int[][] board = grid(cells);
            assertEquals(sample[0], display(sample[1]),
                    engine.search(board, 2, Difficulty.PROFESSIONAL, true, () -> false, 100, 0));
            assertEquals("opening_book", engine.getStopReason());
            assertTrue(OpeningBook.defaultBook().candidates(cells, 2, false, Difficulty.MASTER).isEmpty());
        }
    }

    @Test public void difficultyAndRuleIsolationAndDeterminism() {
        byte[] position = cells(at(7,7), at(6,8), at(8,7));
        assertTrue(book.candidates(position, GameConst.CHESS_WHITE, false, Difficulty.BEGINNER).isEmpty());
        assertTrue(book.candidates(position, GameConst.CHESS_WHITE, false, Difficulty.AMATEUR).isEmpty());
        assertEquals(List.of(at(9,7), at(8,6)), book.candidates(position, 2, false, Difficulty.PROFESSIONAL));
        assertEquals(List.of(at(9,7), at(8,6)), book.candidates(position, 2, false, Difficulty.MASTER));
        assertEquals(List.of(at(7,8)), book.candidates(position, 2, true, Difficulty.PROFESSIONAL));
        assertTrue(book.candidates(position, 1, false, Difficulty.MASTER).isEmpty());
        for (int i = 0; i < 10; i++)
            assertEquals(List.of(at(9,7), at(8,6)), book.candidates(position, 2, false, Difficulty.PROFESSIONAL));
        byte[] master = cells(at(7,7), at(7,8), at(8,8));
        assertTrue(book.candidates(master, 2, false, Difficulty.PROFESSIONAL).isEmpty());
        assertEquals(List.of(at(6,6)), book.candidates(master, 2, false, Difficulty.MASTER));
    }

    @Test public void allEightSymmetriesPreserveColorsAndMove() {
        int[] sequence = {at(7,7), at(6,8), at(8,7)};
        for (int symmetry = 0; symmetry < 8; symmetry++) {
            int[] transformed = new int[sequence.length];
            for (int i = 0; i < sequence.length; i++) transformed[i] = OpeningBook.transform(sequence[i], symmetry);
            byte[] position = cells(transformed);
            assertEquals(1, position[transformed[0]]);
            assertEquals(2, position[transformed[1]]);
            assertEquals(1, position[transformed[2]]);
            assertTrue(book.candidates(position, 2, false, Difficulty.PROFESSIONAL)
                    .contains(OpeningBook.transform(at(9,7), symmetry)));
        }
    }

    @Test public void searchUsesBookAfterImmediateWinAndDefense() {
        SearchEngine engine = new SearchEngine(new Random(1), book);
        byte[] position = cells(at(7,7), at(6,8), at(8,7));
        assertEquals(at(9,7), engine.search(grid(position), 2, Difficulty.PROFESSIONAL, false,
                () -> false, 1000, 0));
        assertEquals("opening_book", engine.getStopReason());
        assertEquals(0, engine.getLastDepth());
        assertEquals(0, engine.getNodes());

        byte[] win = cells(at(7,3),at(0,0),at(7,4),at(0,1),at(7,5),at(0,2),at(7,6),at(1,0));
        int winningMove = engine.search(grid(win), 1, Difficulty.PROFESSIONAL, false,
                () -> false, 1000, 0);
        assertTrue(PatternAnalyzer.isWinningMove(win, Board.xOf(winningMove), Board.yOf(winningMove), 1, false));
        assertNotEquals("opening_book", engine.getStopReason());
        byte[] defend = cells(at(0,0),at(7,3),at(0,1),at(7,4),at(0,2),at(7,5),at(1,0),at(7,6));
        int defense = engine.search(grid(defend), 1, Difficulty.PROFESSIONAL, false,
                () -> false, 1000, 0);
        assertTrue(defense == at(7,2) || defense == at(7,7));
        assertNotEquals("opening_book", engine.getStopReason());
    }

    @Test public void invalidResourceFailsWithLocationAndMissFallsBack() {
        try {
            OpeningBook.load("/ai/opening-book-invalid.tsv");
            fail("expected validation failure");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("opening-book-invalid.tsv:1"));
            assertTrue(expected.getMessage().contains("illegal sequence move"));
        }
        try {
            OpeningBook.load("/ai/opening-book-invalid-move.tsv");
            fail("expected recommended-move validation failure");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("opening-book-invalid-move.tsv:1"));
            assertTrue(expected.getMessage().contains("illegal recommended move"));
        }
        SearchEngine engine = new SearchEngine(new Random(1), book);
        int[][] empty = new int[15][15];
        int move = engine.search(empty, 1, Difficulty.PROFESSIONAL, false, () -> false, 100, 0);
        assertTrue(move >= 0);
        assertNotEquals("opening_book", engine.getStopReason());
    }
}
