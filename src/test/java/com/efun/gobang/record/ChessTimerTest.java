package com.efun.gobang.record;

import com.efun.gobang.control.ChessCtrl;
import com.efun.gobang.constant.GameConst;
import org.junit.Test;
import static org.junit.Assert.*;

public class ChessTimerTest {
    @Test public void turnSwitchSettlesOldSideAndStartsNewSide() {
        ChessRecord record = ChessRecord.getInstance(); record.stopTimer();
        ChessRecord old = record.snapshotForSave();
        try {
            record.resetTime(); record.setStatus(GameConst.STATE_START); record.setChessType(GameConst.CHESS_BLACK);
            record.startTimer(); record.setCurrentStartTime(System.currentTimeMillis() - 5000);
            new ChessCtrl(record, null, null).setChessParams();
            assertEquals(GameConst.CHESS_WHITE, record.getChessType());
            assertTrue(record.getBlackTime() >= 5000); assertTrue(record.getWhiteTime() < 1000);
            assertTrue(record.isTimerRunning());
            record.stopTimer(); record.setStatus(GameConst.STATE_PAUSE);
            new ChessCtrl(record, null, null).setChessParams(); assertFalse(record.isTimerRunning());
        } finally { record.stopTimer(); ChessRecord.setChessRecord(old); }
    }
}
