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
import java.util.Random;

import org.junit.Test;

/**
 * 难度分级：感知度/分值表、跳活三、叉杀识别、禁手认知与搜索预算。
 */
public class DifficultyPerceptionTest {

    private static int idx(int col, int visualRow) {
        return (15 - visualRow) * 15 + col;
    }

    // ============================ 感知曲线 ============================

    @Test
    public void clarityHasFloorAndDependsOnComplexity() {
        assertEquals(100, Difficulty.BEGINNER.clarityForComplexity(0));
        assertEquals(73, Difficulty.BEGINNER.clarityForComplexity(.5));
        assertEquals(45, Difficulty.BEGINNER.clarityForComplexity(1));
        assertEquals(45, Difficulty.BEGINNER.clarityForComplexity(10));
        assertEquals(100, Difficulty.MASTER.clarityForComplexity(1));
    }

    @Test
    public void exactDifficultyParameters() {
        int[][] expected = {{2,8,5000,250,250,0,45}, {5,12,30000,450,1000,2,75},
                {9,16,90000,900,3000,8,90}, {13,20,180000,1400,6000,12,100}};
        for (Difficulty d : Difficulty.values()) {
            int[] e = expected[d.ordinal()];
            assertEquals(e[0], d.maxDepth);
            assertEquals(e[1], d.candidateCount);
            assertEquals(e[2], d.nodeBudget);
            assertEquals(e[3], d.thinkDelayMs);
            assertEquals(e[4], d.timeBudgetMs);
            assertEquals(e[5], d.vcfPly);
            assertEquals(e[6], d.clarityFloor);
            assertEquals(d == Difficulty.BEGINNER, d.decayLiveThree);
        }
    }

    @Test
    public void onlyNoviceLiveThreeScoreDecaysAndFlagsStayUnchanged() {
        for (int color : new int[]{GameConst.CHESS_BLACK, GameConst.CHESS_WHITE}) {
            for (int clarity : new int[]{0, 45, 73, 100}) {
                int[] original = PatternAnalyzer.pointTable(color, clarity);
                for (Difficulty d : Difficulty.values()) {
                    int[] actual = PatternAnalyzer.pointTable(color, clarity, d.decayLiveThree);
                    int liveThrees = 0;
                    for (int code = 0; code < original.length; code++) {
                        int expected = original[code];
                        if (PatternAnalyzer.typeOf(color, code) == PatternAnalyzer.LIVE_THREE) {
                            liveThrees++;
                            if (d.decayLiveThree) expected = (expected & ~PatternAnalyzer.VALUE_MASK)
                                    | (PatternAnalyzer.BASE[PatternAnalyzer.LIVE_THREE] * clarity / 100);
                        }
                        assertEquals(expected, actual[code]);
                    }
                    assertTrue(liveThrees > 0);
                }
            }
        }
    }

    @Test
    public void pointTablesPreserveLinearDecayForEveryPattern() {
        for (int color : new int[]{GameConst.CHESS_BLACK, GameConst.CHESS_WHITE}) {
            int[] fullTable = PatternAnalyzer.pointTable(color, 100);
            for (int clarity : new int[]{-1, 0, 20, 35, 45, 67, 100, 101}) {
                for (boolean beginner : new boolean[]{false, true}) {
                    int[] table = PatternAnalyzer.pointTable(color, clarity, beginner);
                    for (int code = 0; code < table.length; code++) {
                        int type = PatternAnalyzer.typeOf(color, code);
                        boolean decays = type == PatternAnalyzer.ONE || type == PatternAnalyzer.SLEEP_TWO
                                || type == PatternAnalyzer.LIVE_TWO || type == PatternAnalyzer.SLEEP_THREE
                                || type == PatternAnalyzer.JUMP_LIVE_THREE
                                || (type == PatternAnalyzer.LIVE_THREE && beginner);
                        int value = PatternAnalyzer.BASE[type];
                        if (decays) value = value * Math.max(0, Math.min(100, clarity)) / 100;
                        int flags = fullTable[code] & ~PatternAnalyzer.VALUE_MASK;
                        if (type == PatternAnalyzer.JUMP_LIVE_THREE && value == 0) flags = 0;
                        assertEquals(value | flags, table[code]);
                    }
                }
            }
        }
    }

    // ============================ 跳活三 ============================

    // 以下使用棋盘下标：x 为行，y 为列，均从 0 开始。

    @Test
    public void jumpLiveThreeIsClassified() {
        // (5,5)(5,6) 已有白子，落 (5,8)（空 (5,7)）→ 跳活三
        byte[] b = cells(Collections.emptyList(), Arrays.asList(p(5, 5), p(5, 6)));
        assertEquals(PatternAnalyzer.JUMP_LIVE_THREE,
                PatternAnalyzer.classifyAt(b, 5, 8, GameConst.CHESS_WHITE, 0, 1));
    }

    @Test
    public void banCountsJumpLiveThree() {
        // 黑 (3,8)(4,8)（落 (5,8) 成直线活三）+ (5,5)(5,6)（落 (5,8) 成跳活三）→ 三三禁手
        byte[] b = cells(Arrays.asList(p(3, 8), p(4, 8), p(5, 5), p(5, 6)), Collections.emptyList());
        assertEquals(PatternAnalyzer.LIVE_THREE,
                PatternAnalyzer.classifyAt(b, 5, 8, GameConst.CHESS_BLACK, 1, 0));
        assertEquals(PatternAnalyzer.JUMP_LIVE_THREE,
                PatternAnalyzer.classifyAt(b, 5, 8, GameConst.CHESS_BLACK, 0, 1));
        assertEquals("三三禁手", PatternAnalyzer.banType(b, 5, 8));
    }

    // ============================ 叉杀识别 ============================

    @Test
    public void forkDoubleThree() {
        // 白 (3,8)(4,8) + (5,5)(5,6)；落 (5,8) → 直线活三 + 跳活三
        byte[] b = cells(Collections.emptyList(), Arrays.asList(p(3, 8), p(4, 8), p(5, 5), p(5, 6)));
        assertEquals(1, PatternAnalyzer.forkClass(b, 5, 8, GameConst.CHESS_WHITE, true));
        // 看不见跳活三时只剩一路活三 → 不构成叉
        assertEquals(0, PatternAnalyzer.forkClass(b, 5, 8, GameConst.CHESS_WHITE, false));
    }

    @Test
    public void forkFourThree() {
        // 白 (2,8)(3,8)(4,8) + (5,6)(5,7)；落 (5,8) → 活四 + 活三
        byte[] b = cells(Collections.emptyList(),
                Arrays.asList(p(2, 8), p(3, 8), p(4, 8), p(5, 6), p(5, 7)));
        assertEquals(2, PatternAnalyzer.forkClass(b, 5, 8, GameConst.CHESS_WHITE, true));
    }

    @Test
    public void forkPremiumAppliesOnlyWhenPerceived() {
        // 白 (3,8)(4,8) + (5,5)(5,6)；落 (5,8) 是双三叉
        byte[] b = cells(Collections.emptyList(), Arrays.asList(p(3, 8), p(4, 8), p(5, 5), p(5, 6)));
        int[] tabW = PatternAnalyzer.pointTable(GameConst.CHESS_WHITE, 100);
        int[] tabB = PatternAnalyzer.pointTable(GameConst.CHESS_BLACK, 100);
        int idx = Board.index(5, 8);
        int noFork = PatternAnalyzer.pointScore(b, idx, tabW, tabB, 0);
        int withFork = PatternAnalyzer.pointScore(b, idx, tabW, tabB, 100);
        assertTrue("看出叉杀时排序分应显著更高", withFork - noFork >= PatternAnalyzer.FORK_DOUBLE_THREE);
    }

    @Test
    public void forkDoubleFour() {
        // 白 (2,8)(3,8)(4,8) + (5,5)(5,6)(5,7)；落 (5,8) → 两个活四
        byte[] b = cells(Collections.emptyList(),
                Arrays.asList(p(2, 8), p(3, 8), p(4, 8), p(5, 5), p(5, 6), p(5, 7)));
        assertEquals(3, PatternAnalyzer.forkClass(b, 5, 8, GameConst.CHESS_WHITE, true));
    }

    // ============================ 禁手认知分级 ============================

    /** 纯禁手取胜局面：白 L12 成四，唯一五连点 H12 是黑三三禁手。 */
    private static int[][] banWinPosition() {
        int[][] c = new int[15][15];
        // 白 I12,J12,K12
        c[3][8] = GameConst.CHESS_WHITE;
        c[3][9] = GameConst.CHESS_WHITE;
        c[3][10] = GameConst.CHESS_WHITE;
        // 黑 M12,G12,H10,H11,I11,J10
        c[3][12] = GameConst.CHESS_BLACK;
        c[3][6] = GameConst.CHESS_BLACK;
        c[5][7] = GameConst.CHESS_BLACK;
        c[4][7] = GameConst.CHESS_BLACK;
        c[4][8] = GameConst.CHESS_BLACK;
        c[5][9] = GameConst.CHESS_BLACK;
        return c;
    }

    @Test
    public void allLevelsUnderstandForbiddenWin() {
        int[][] pos = banWinPosition();
        int l12 = idx(11, 12);
        assertEquals("业余应利用禁手取胜", l12,
                new SearchEngine(new Random(1)).search(pos, GameConst.CHESS_WHITE, Difficulty.AMATEUR, true));
        assertEquals("职业应利用禁手取胜", l12,
                new SearchEngine(new Random(1)).search(pos, GameConst.CHESS_WHITE, Difficulty.PROFESSIONAL, true));
        assertEquals("大师应利用禁手取胜", l12,
                new SearchEngine(new Random(1)).search(pos, GameConst.CHESS_WHITE, Difficulty.MASTER, true));
        assertEquals("新手也必须准确识别规则", l12,
                new SearchEngine(new Random(1)).search(pos, GameConst.CHESS_WHITE, Difficulty.BEGINNER, true));
    }

    @Test
    public void banOffMeansNoBanModel() {
        // 关闭禁手后，各难度不使用禁手规则判断；新手档不应继续选择原来的禁手取胜点。
        int[][] pos = banWinPosition();
        int l12 = idx(11, 12);
        for (Difficulty d : Difficulty.values()) {
            int mv = new SearchEngine(new Random(1)).search(pos, GameConst.CHESS_WHITE, d, false);
            assertTrue(mv >= 0);
            // 新手档应选择其他落子；其余档位只检查是否返回有效索引。
            if (d == Difficulty.BEGINNER) assertNotEquals(l12, mv);
        }
    }

    @Test
    public void difficultyFieldsAreLaddered() {
        assertEquals(0, Difficulty.BEGINNER.vcfPly);
        assertTrue(Difficulty.BEGINNER.clarityFloor < Difficulty.AMATEUR.clarityFloor);
        assertTrue(Difficulty.AMATEUR.vcfPly > 0);
        assertTrue(Difficulty.PROFESSIONAL.vcfPly > Difficulty.AMATEUR.vcfPly);
        assertTrue(Difficulty.MASTER.vcfPly > Difficulty.PROFESSIONAL.vcfPly);
        assertTrue(Difficulty.BEGINNER.nodeBudget < Difficulty.AMATEUR.nodeBudget);
    }
}
