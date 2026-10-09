package com.efun.gobang.control;

import com.efun.gobang.constant.GameConst;
import com.efun.gobang.record.ChessProperties;
import com.efun.gobang.record.ChessRecord;
import javax.swing.SwingUtilities;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

public class ChessLifecycleTest {
    private final ChessRecord record = ChessRecord.getInstance();
    private final ChessCtrl ctrl = new ChessCtrl(record, null, null);
    private ChessRecord original;

    @Before public void before() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            record.stopTimer();
            original = record.snapshotForSave();
            record.resetGame();
            record.setMode(GameConst.MODE_PERSONAL);
        });
    }
    @After public void after() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ctrl.endGame();
            ChessRecord.setChessRecord(original);
        });
    }
    private void addMove() {
        ChessProperties move = new ChessProperties();
        move.setX(7); move.setY(7); move.setType(GameConst.CHESS_BLACK);
        record.setChess(7, 7, GameConst.CHESS_BLACK);
        record.addChess(move);
        record.setChessType(GameConst.CHESS_WHITE);
    }

    @Test public void modeSwitchClearsBothActiveAndPausedGames() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (int status : new int[]{GameConst.STATE_START, GameConst.STATE_PAUSE}) {
                record.resetGame(); record.setMode(GameConst.MODE_PERSONAL);
                addMove(); record.setStatus(status);
                if (status == GameConst.STATE_START) record.startTimer();
                long revision = record.getRevision();
                ctrl.changeMode(GameConst.MODE_AI);
                assertEquals(GameConst.STATE_END, record.getStatus());
                assertEquals(GameConst.MODE_AI, record.getMode());
                assertEquals(0, record.getChessSum());
                assertEquals(0, record.getChess(7, 7));
                assertEquals(GameConst.CHESS_BLACK, record.getChessType());
                assertEquals(0, record.getWinner());
                assertFalse(record.isTimerRunning());
                assertTrue(record.getRevision() > revision);
            }
        });
    }

    @Test public void terminalSwitchKeepsMovesAndLeavesReplay() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            addMove(); record.setStatus(GameConst.STATE_END); record.setWinner(GameConst.CHESS_WHITE);
            class Replay extends ReplayController {
                boolean active = true;
                Replay() { super(record, null, null, ctrl); }
                @Override public boolean isActive() { return active; }
                @Override public void exitReplay() { active = false; }
            }
            Replay replay = new Replay(); ctrl.setReplayController(replay);
            ctrl.changeMode(GameConst.MODE_AI);
            assertFalse(replay.isActive());
            assertEquals(1, record.getChessSum());
            assertEquals(GameConst.CHESS_WHITE, record.getWinner());
        });
    }

    @Test public void pauseResumeAndEndSettleTimeAndKeepBoard() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            addMove(); ctrl.resume();
            record.setCurrentStartTime(System.currentTimeMillis() - 2000);
            ctrl.pause();
            long elapsed = record.getWhiteTime();
            assertTrue(elapsed >= 2000); assertFalse(record.isTimerRunning());
            assertEquals(GameConst.STATE_PAUSE, record.getStatus());
            ctrl.resume(); assertTrue(record.isTimerRunning());
            assertTrue(record.getWhiteTime() >= elapsed);
            ctrl.endGame(); assertFalse(record.isTimerRunning());
            assertEquals(GameConst.STATE_END, record.getStatus());
            assertEquals(1, record.getChessSum());
            ctrl.newGame(); assertTrue(record.isTimerRunning());
            assertEquals(0, record.getChessSum());
            assertEquals(0, record.getWhiteTime());
        });
    }

    @Test public void importedStatusControlsWhetherClockStarts() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            addMove();
            for (int status : new int[]{GameConst.STATE_START, GameConst.STATE_PAUSE, GameConst.STATE_END}) {
                record.setStatus(status);
                ChessRecord loaded = record.snapshotForSave();
                ctrl.applyLoadedRecord(loaded);
                assertSame(record, ChessRecord.getInstance());
                assertEquals(status, record.getStatus());
                assertEquals(status == GameConst.STATE_START, record.isTimerRunning());
                assertEquals(1, record.getChessSum());
            }
        });
    }

    @Test public void selectedSideCommitsAtNewGameAndWhiteTriggersAiOpening() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            record.setMode(GameConst.MODE_AI);
            record.setPlayerSide(GameConst.CHESS_BLACK);
            addMove(); record.setStatus(GameConst.STATE_END);
            class OpeningAI extends com.efun.gobang.ai.AIController {
                int openings;
                OpeningAI() { super(record, ctrl); }
                @Override public void makeMove() {
                    assertTrue(record.isAITurn());
                    assertEquals(GameConst.CHESS_BLACK, record.getChessType());
                    openings++;
                }
            }
            OpeningAI ai = new OpeningAI(); ctrl.setAiController(ai);
            try {
                ctrl.newGame(GameConst.CHESS_WHITE);
                assertEquals(GameConst.CHESS_WHITE, record.getPlayerSide());
                assertEquals(0, record.getChessSum());
                assertEquals(1, ai.openings);
                ctrl.endGame(); ctrl.newGame();
                assertEquals(GameConst.CHESS_WHITE, record.getPlayerSide());
                assertEquals(2, ai.openings);
                ctrl.endGame(); ctrl.newGame(GameConst.CHESS_BLACK);
                assertEquals(GameConst.CHESS_BLACK, record.getPlayerSide());
                assertEquals(2, ai.openings);
                long revision = record.getRevision();
                assertThrows(IllegalArgumentException.class, () -> ctrl.newGame(0));
                assertEquals(revision, record.getRevision());
                assertEquals(GameConst.CHESS_BLACK, record.getPlayerSide());
            } finally { ai.shutdown(); ctrl.setAiController(null); }
        });
    }

    @Test public void rejectedModeDoesNotMutateRecord() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            addMove(); long revision = record.getRevision();
            assertThrows(IllegalArgumentException.class, () -> ctrl.changeMode(GameConst.MODE_NETWORK));
            assertEquals(revision, record.getRevision());
            assertEquals(GameConst.MODE_PERSONAL, record.getMode());
            assertEquals(1, record.getChessSum());
        });
    }
}
