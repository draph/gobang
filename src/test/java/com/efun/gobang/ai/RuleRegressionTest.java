package com.efun.gobang.ai;

import org.junit.Test;
import java.util.Arrays;
import java.util.Random;
import static org.junit.Assert.*;

public class RuleRegressionTest {
    private static byte[] black(int[]... points) {
        byte[] b = new byte[225];
        for (int[] p : points) b[p[0] * 15 + p[1]] = 1;
        return b;
    }
    private static int[] p(int x, int y) { return new int[]{x, y}; }

    @Test public void gapsAreNeitherFiveNorOpenFour() {
        byte[] b = black(p(5,7), p(6,7), p(9,7), p(10,7));
        assertFalse(PatternAnalyzer.fiveAt(b,7,7,1));
        assertNotEquals(PatternAnalyzer.FIVE, PatternAnalyzer.classifyAt(b,7,7,1,1,0));
        b[10*15+7] = 0;
        assertEquals(PatternAnalyzer.FOUR, PatternAnalyzer.classifyAt(b,7,7,1,1,0));
        b[4*15+7] = b[10*15+7] = 2;
        assertEquals(PatternAnalyzer.FOUR, PatternAnalyzer.classifyAt(b,7,7,1,1,0));
    }

    @Test public void blockedStonesCannotContributeToPattern() {
        byte[] b=black(p(9,7),p(10,7));b[8*15+7]=2;
        int withBlocked=PatternAnalyzer.classifyAt(b,7,7,1,1,0);
        b[9*15+7]=b[10*15+7]=0;
        assertEquals(PatternAnalyzer.ONE,withBlocked);
        assertEquals(withBlocked,PatternAnalyzer.classifyAt(b,7,7,1,1,0));
        b[5*15+7]=b[8*15+7]=2;b[6*15+7]=1;
        assertEquals(PatternAnalyzer.NONE,PatternAnalyzer.classifyAt(b,7,7,1,1,0));
    }

    @Test public void sameLineDoubleFourAndOpenFourDeduplication() {
        byte[] b = black(p(3,7),p(5,7),p(6,7),p(9,7));
        assertEquals("四四禁手", PatternAnalyzer.banType(b,7,7));
        b = black(p(4,7),p(5,7),p(6,7));
        assertNull(PatternAnalyzer.banType(b,7,7));
    }

    @Test public void exactFiveWinsEvenWithAnotherOverline() {
        byte[] b = black(p(3,7),p(4,7),p(5,7),p(6,7),p(7,4),p(7,5),p(7,6),p(7,8),p(7,9));
        assertNull(PatternAnalyzer.banType(b,7,7));
        assertTrue(PatternAnalyzer.isWinningMove(b,7,7,1,true));
    }

    @Test public void overlineIsOnlyWinningForWhiteOrFreestyle() {
        byte[] b = black(p(3,7),p(4,7),p(5,7),p(7,7),p(8,7));
        assertFalse(PatternAnalyzer.isLegalMove(b,6,7,1,true));
        assertFalse(PatternAnalyzer.isWinningMove(b,6,7,1,true));
        assertTrue(PatternAnalyzer.isWinningMove(b,6,7,1,false));
        for (int i=0;i<225;i++) if(b[i]==1)b[i]=2;
        assertTrue(PatternAnalyzer.isWinningMove(b,6,7,2,true));
    }

    @Test public void fakeThreeCannotExtendThroughOverline() {
        // 纵向三只能补 (8,7) 成直四，但该点横向会长连；另一向真三不构成双三。
        byte[] b = black(p(5,7),p(6,7),p(7,5),p(7,6),
                p(8,3),p(8,4),p(8,5),p(8,6),p(8,8));
        b[3*15+7] = 2; // 补 (4,7) 的四只有一个开放端，不能成为直四
        assertEquals("长连禁手", PatternAnalyzer.banType(b,8,7));
        assertNull(PatternAnalyzer.banType(b,7,7));
    }

    @Test public void ruleQueriesRestoreInputAndAreRotationInvariant() {
        Random random = new Random(917);
        for(int n=0;n<200;n++) {
            byte[] b=new byte[225];
            for(int k=0;k<20;k++) b[(3+random.nextInt(9))*15+3+random.nextInt(9)]=(byte)(1+random.nextInt(2));
            b[112]=0;
            byte[] before=b.clone(), rotated=new byte[225];
            String ban=PatternAnalyzer.banType(b,7,7);
            assertArrayEquals(before,b);
            for(int x=0;x<15;x++)for(int y=0;y<15;y++)rotated[(14-y)*15+x]=b[x*15+y];
            assertEquals(ban, PatternAnalyzer.banType(rotated,7,7));
        }
    }
}
