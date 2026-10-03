package com.efun.gobang.ai;

import static com.efun.gobang.ai.TestBoards.cells;
import static com.efun.gobang.ai.TestBoards.p;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.efun.gobang.constant.GameConst;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

public class PatternAnalyzerTest {

    @Test
    public void fiveAtDetectsHorizontalFive() {
        byte[] b = cells(Arrays.asList(p(3, 7), p(4, 7), p(5, 7), p(6, 7)), Collections.emptyList());
        assertTrue(PatternAnalyzer.fiveAt(b, 7, 7, GameConst.CHESS_BLACK));
        assertFalse(PatternAnalyzer.fiveAt(b, 7, 7, GameConst.CHESS_WHITE));
    }

    @Test
    public void fiveAtDetectsDiagonal() {
        byte[] b = cells(Arrays.asList(p(3, 3), p(4, 4), p(5, 5), p(6, 6)), Collections.emptyList());
        assertTrue(PatternAnalyzer.fiveAt(b, 7, 7, GameConst.CHESS_BLACK));
    }

    @Test
    public void liveThreeClassification() {
        // _XX，在 (7,7) 落子后为 _XXX_
        byte[] liveThree = cells(Arrays.asList(p(5, 7), p(6, 7)), Collections.emptyList());
        assertEquals(PatternAnalyzer.LIVE_THREE,
                PatternAnalyzer.classifyAt(liveThree, 7, 7, GameConst.CHESS_BLACK, 1, 0));
    }

    @Test
    public void rushFourAndOpenFourClassification() {
        // 上端被白子堵住：白(2,7)，黑(3,7)(4,7)(5,7)，落 (6,7) -> 冲四
        byte[] rushFour = cells(Arrays.asList(p(3, 7), p(4, 7), p(5, 7)),
                Arrays.asList(p(2, 7)));
        assertEquals(PatternAnalyzer.FOUR,
                PatternAnalyzer.classifyAt(rushFour, 6, 7, GameConst.CHESS_BLACK, 1, 0));

        // 两端皆空：黑(3,7)(4,7)(5,7)，落 (6,7) -> 活四
        byte[] openFour = cells(Arrays.asList(p(3, 7), p(4, 7), p(5, 7)),
                Collections.emptyList());
        assertEquals(PatternAnalyzer.OPEN_FOUR,
                PatternAnalyzer.classifyAt(openFour, 6, 7, GameConst.CHESS_BLACK, 1, 0));
    }

    @Test
    public void overlineIsForbidden() {
        byte[] b = cells(Arrays.asList(
                p(4, 7), p(5, 7), p(6, 7), p(7, 7), p(8, 7)), Collections.emptyList());
        assertEquals("长连禁手", PatternAnalyzer.banType(b, 3, 7));
        assertEquals("长连禁手", PatternAnalyzer.banType(b, 9, 7));
    }

    @Test
    public void exactFiveIsNotForbidden() {
        byte[] b = cells(Arrays.asList(
                p(4, 7), p(5, 7), p(6, 7), p(7, 7)), Collections.emptyList());
        assertNull(PatternAnalyzer.banType(b, 3, 7));
    }

    @Test
    public void doubleFourIsForbidden() {
        // 纵向 (3,7)(4,7)(5,7) + 横向 (6,4)(6,5)(6,6)，落在 (6,7) 同时成两个四
        byte[] b = cells(Arrays.asList(
                p(3, 7), p(4, 7), p(5, 7),
                p(6, 4), p(6, 5), p(6, 6)), Collections.emptyList());
        assertEquals("四四禁手", PatternAnalyzer.banType(b, 6, 7));
    }

    @Test
    public void doubleThreeIsForbidden() {
        // 纵向 (4,7)(5,7) + 横向 (6,5)(6,6)，落在 (6,7) 同时成两个活三
        byte[] b = cells(Arrays.asList(
                p(4, 7), p(5, 7),
                p(6, 5), p(6, 6)), Collections.emptyList());
        assertEquals("三三禁手", PatternAnalyzer.banType(b, 6, 7));
    }

    @Test
    public void singleThreeIsNotForbidden() {
        byte[] b = cells(Arrays.asList(p(4, 7), p(5, 7)), Collections.emptyList());
        assertNull(PatternAnalyzer.banType(b, 6, 7));
    }
}
