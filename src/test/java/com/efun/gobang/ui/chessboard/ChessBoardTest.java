package com.efun.gobang.ui.chessboard;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.efun.gobang.animation.ChessEffect;
import com.efun.gobang.constant.GameConst;
import com.efun.gobang.control.ChessCtrl;
import com.efun.gobang.record.ChessProperties;
import com.efun.gobang.record.ChessRecord;
import com.efun.gobang.ui.constant.ViewConst;

import java.lang.reflect.Field;
import javax.swing.SwingUtilities;
import org.junit.Before;
import org.junit.After;

import org.junit.Test;

/**
 * 回归测试：重建棋盘（导入棋局等）必须先停掉上一局的落子闪烁，
 * 并按棋局状态恢复显示：进行中的棋局最后一手闪烁，终局不闪。
 */
public class ChessBoardTest {
    private ChessRecord original;
    @Before public void saveState() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ChessRecord record = ChessRecord.getInstance();
            record.stopTimer();
            original = record.snapshotForSave();
        });
    }
    @After public void restoreState() throws Exception {
        SwingUtilities.invokeAndWait(() -> ChessRecord.setChessRecord(original));
    }
    private static void onEdt(CheckedAction action) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try { action.run(); } catch (Exception e) { throw new RuntimeException(e); }
        });
    }
    private interface CheckedAction { void run() throws Exception; }


    @Test
    public void rebuildStopsPreviousBlink() throws Exception {
        onEdt(() -> {
        ChessRecord record = ChessRecord.getInstance();
        record.getChessList().clear();
        record.setStatus(GameConst.STATE_END);
        record.setWinner(GameConst.CHESS_NULL);

        ChessBoard board = new ChessBoard(null);
        ChessCtrl ctrl = new ChessCtrl(record, board, null);
        board.initialize(ctrl);

        ChessProperties move = new ChessProperties();
        move.setX(7);
        move.setY(7);
        move.setType(GameConst.CHESS_BLACK);
        record.addChess(move);

        ChessProperties last = record.getLastChess();
        ChessLabel label = board.getChessLabel()[last.getX()][last.getY()];
        label.setClick(true);
        label.setImage(ViewConst.IMG_BLACK);
        ChessEffect effect = new ChessEffect(label);
        effect.start();
        setChessEffect(ctrl, effect);

        board.createChessBoardByRecord();

        assertFalse("重建棋盘必须停掉上一局的闪烁特效", effect.isRunning());
        assertNull("终局棋局重建后不应有闪烁特效", getChessEffect(ctrl));
        });
    }

    @Test
    public void rebuildBlinksLastMoveForRunningGame() throws Exception {
        onEdt(() -> {
            assertLastMoveBlinks(GameConst.STATE_START);
            assertLastMoveBlinks(GameConst.STATE_PAUSE);
        });
    }

    private void assertLastMoveBlinks(int status) throws Exception {
        ChessRecord record = ChessRecord.getInstance();
        record.getChessList().clear();
        record.setStatus(status);
        record.setWinner(GameConst.CHESS_NULL);

        ChessBoard board = new ChessBoard(null);
        ChessCtrl ctrl = new ChessCtrl(record, board, null);
        board.initialize(ctrl);

        ChessProperties move = new ChessProperties();
        move.setX(7);
        move.setY(7);
        move.setType(GameConst.CHESS_BLACK);
        record.addChess(move);

        board.createChessBoardByRecord();

        ChessEffect effect = getChessEffect(ctrl);
        assertNotNull("进行中棋局重建后最后一手应闪烁", effect);
        assertTrue("最后一手闪烁定时器应处于运行状态", effect.isRunning());
        ctrl.closeChessEffect();
    }

    private void setChessEffect(ChessCtrl ctrl, ChessEffect effect) throws Exception {
        Field field = ChessCtrl.class.getDeclaredField("chessEffect");
        field.setAccessible(true);
        field.set(ctrl, effect);
    }

    private ChessEffect getChessEffect(ChessCtrl ctrl) throws Exception {
        Field field = ChessCtrl.class.getDeclaredField("chessEffect");
        field.setAccessible(true);
        return (ChessEffect) field.get(ctrl);
    }
}
