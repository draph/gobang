package com.efun.gobang.ai;

import org.junit.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public class OpeningVarietyTest {
    private static Random fixedIndex(int index) {
        return new Random(0) {
            @Override public int nextInt(int bound) {
                assertEquals(24, bound);
                return index;
            }
        };
    }

    private static Random noRandom() {
        return new Random(0) {
            @Override public int nextInt(int bound) {
                throw new AssertionError("unexpected opening randomness");
            }
        };
    }

    @Test public void blackAlwaysStartsAtCenterForEveryDifficultyAndRule() {
        SearchEngine engine = new SearchEngine(noRandom());
        for (Difficulty difficulty : Difficulty.values()) {
            for (boolean ban : new boolean[]{false, true}) {
                int[][] empty = new int[15][15];
                for (int game = 0; game < 8; game++) {
                    assertEquals(Board.index(7, 7),
                            engine.search(empty, 1, difficulty, ban, () -> false, 0, 0));
                    assertEquals("opening_center", engine.getStopReason());
                    assertEquals(0, engine.getNodes());
                }
                for (int[] row : empty) assertArrayEquals(new int[15], row);
            }
        }
    }

    @Test public void allTwentyFourRepliesAreReachableForEveryDifficultyAndRule() {
        for (Difficulty difficulty : Difficulty.values()) {
            for (boolean ban : new boolean[]{false, true}) {
                Set<Integer> moves = new HashSet<>();
                int inner = 0, outer = 0;
                for (int index = 0; index < 24; index++) {
                    SearchEngine engine = new SearchEngine(fixedIndex(index));
                    GameAI ai = new GameAI(engine);
                    int[][] position = new int[15][15];
                    position[7][7] = 1;
                    SearchRequest request = new SearchRequest(position, 0, 2, difficulty, ban,
                            com.efun.gobang.constant.GameConst.MODE_AI);
                    SearchResult result = ai.search(request, () -> false);
                    assertTrue(result.hasMove());
                    int move = Board.index(result.getX(), result.getY());
                    assertTrue(moves.add(move));
                    int ring = Math.max(Math.abs(result.getX() - 7), Math.abs(result.getY() - 7));
                    assertTrue(ring == 1 || ring == 2);
                    if (ring == 1) inner++; else outer++;
                    assertEquals("opening_random", engine.getStopReason());
                    assertEquals(0, engine.getNodes());
                    assertEquals(move, engine.search(position, 2, difficulty, ban, () -> false, 0, 0));
                    assertEquals(1, request.stoneCount());
                    int[][] copy = request.boardCopy();
                    for (int x = 0; x < 15; x++) {
                        for (int y = 0; y < 15; y++) {
                            int expected = x == 7 && y == 7 ? 1 : 0;
                            assertEquals(expected, position[x][y]);
                            assertEquals(expected, copy[x][y]);
                        }
                    }
                }
                assertEquals(24, moves.size());
                assertEquals(8, inner);
                assertEquals(16, outer);
            }
        }
    }

    @Test public void nonstandardAndLaterPositionsDoNotUseOpeningRandomness() {
        SearchEngine engine = new SearchEngine(noRandom());
        for (Difficulty difficulty : Difficulty.values()) {
            for (boolean ban : new boolean[]{false, true}) {
                for (int[][] position : new int[][][]{firstStone(4, 6, 1), firstStone(7, 7, 2),
                        laterPosition()}) {
                    int side = position[7][8] == 2 ? 1 : 2;
                    int first = engine.search(position, side, difficulty, ban, () -> false, 0, 0);
                    assertTrue(first >= 0);
                    assertEquals(0, position[Board.xOf(first)][Board.yOf(first)]);
                    assertNotEquals("opening_random", engine.getStopReason());
                    assertNotEquals("opening_center", engine.getStopReason());
                    assertEquals(first, engine.search(position, side, difficulty, ban, () -> false, 0, 0));
                }
            }
        }
    }

    @Test public void openingCancellationIsHonoredBeforeReturn() {
        for (Difficulty difficulty : Difficulty.values()) {
            for (boolean ban : new boolean[]{false, true}) {
                for (int side : new int[]{1, 2}) {
                    for (int cancelAt : new int[]{1, 2}) {
                        AtomicInteger checks = new AtomicInteger();
                        int[][] position = side == 1 ? new int[15][15] : firstStone(7, 7, 1);
                        assertThrows(CancellationException.class, () -> new SearchEngine(fixedIndex(0))
                                .search(position, side, difficulty, ban,
                                        () -> checks.incrementAndGet() >= cancelAt, 0, 0));
                    }
                }
                AtomicInteger checks = new AtomicInteger();
                assertThrows(CancellationException.class, () -> new SearchEngine(fixedIndex(0))
                        .search(firstStone(7, 7, 1), 2, difficulty, ban,
                                () -> checks.incrementAndGet() >= 3, 0, 0));
            }
        }
    }

    @Test public void injectedSeedReproducesWhiteOpeningSequence() {
        SearchEngine first = new SearchEngine(new Random(42));
        SearchEngine second = new SearchEngine(new Random(42));
        for (int game = 0; game < 32; game++) {
            assertEquals(first.search(firstStone(7, 7, 1), 2, Difficulty.MASTER, true),
                    second.search(firstStone(7, 7, 1), 2, Difficulty.MASTER, true));
        }
    }

    private static int[][] firstStone(int x, int y, int color) {
        int[][] position = new int[15][15];
        position[x][y] = color;
        return position;
    }

    private static int[][] laterPosition() {
        int[][] position = firstStone(7, 7, 1);
        position[7][8] = 2;
        position[8][8] = 1;
        position[8][7] = 2;
        return position;
    }
}
