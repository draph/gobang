package com.efun.gobang.control;

import com.efun.gobang.animation.ChessEffect;
import com.efun.gobang.animation.ResultStampAnimation;
import com.efun.gobang.animation.WinLineAnimation;
import com.efun.gobang.record.ChessProperties;
import com.efun.gobang.record.ChessRecord;
import com.efun.gobang.ui.chessboard.ChessBoard;
import com.efun.gobang.ui.chessboard.ChessLabel;
import com.efun.gobang.ui.popwin.ChessRecordWindow;

import javax.swing.Timer;
import java.util.ArrayList;
import java.util.List;

/**
 * 复盘控制器：终局后按棋谱逐步重现对局。
 * 落子画面、闪烁特效与落子音效均复用正式对局的组件，棋谱窗口按手数逐条显示。
 * 所有操作均应在 EDT 上调用。
 */
public class ReplayController {

    /** 复盘状态变化回调（面板刷新计步与按钮状态） */
    public interface Listener {
        void onReplayStateChanged();
    }

    /** 自动打谱间隔（毫秒） */
    private static final int AUTO_INTERVAL_MS = 2000;

    private final ChessRecord chessRecord;
    private final ChessBoard chessBoard;
    private final ChessRecordWindow recordWindow;
    private final ChessCtrl chessCtrl;
    private final Timer autoTimer = new Timer(AUTO_INTERVAL_MS, e -> autoStep());

    private List<ChessProperties> moves = new ArrayList<>();
    private int step;
    private boolean active;
    private ChessEffect chessEffect;
    private Listener listener;

    public ReplayController(ChessRecord record, ChessBoard board, ChessRecordWindow window, ChessCtrl ctrl) {
        this.chessRecord = record;
        this.chessBoard = board;
        this.recordWindow = window;
        this.chessCtrl = ctrl;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isAutoPlaying() {
        return autoTimer.isRunning();
    }

    public int getStep() {
        return step;
    }

    public int getTotal() {
        return moves.size();
    }

    public boolean canPrev() {
        return active && step > 0;
    }

    public boolean canNext() {
        return active && step < moves.size();
    }

    /**
     * 当前显示的一手棋，尚未落子时返回 null
     */
    public ChessProperties getCurrentMove() {
        return step > 0 && step <= moves.size() ? moves.get(step - 1) : null;
    }

    /**
     * 进入复盘：快照棋谱并回到空盘第 0 手
     */
    public void enterReplay() {
        if (active) {
            return;
        }
        List<ChessProperties> source = chessRecord.getChessList();
        if (source == null || source.isEmpty()) {
            return;
        }
        moves = new ArrayList<>(source);
        step = 0;
        active = true;
        ResultStampAnimation.cancel();
        WinLineAnimation.cancel();
        if (chessCtrl != null) {
            chessCtrl.closeChessEffect();
        }
        closeEffect();
        clearBoard();
        recordWindow.clearAllRecord();
        notifyListener();
    }

    /**
     * 退出复盘：恢复终局棋面与完整棋谱
     */
    public void exitReplay() {
        if (!active) {
            return;
        }
        stopAuto();
        closeEffect();
        active = false;
        step = 0;
        chessBoard.createChessBoardByRecord();
        recordWindow.reloadRecords();
        notifyListener();
    }

    /**
     * 下一步（手动操作会停止自动打谱）
     */
    public void next() {
        if (!active || !canNext()) {
            return;
        }
        stopAuto();
        advance();
    }

    /**
     * 上一步（手动操作会停止自动打谱）
     */
    public void prev() {
        if (!active || step <= 0) {
            return;
        }
        stopAuto();
        ChessProperties move = moves.get(step - 1);
        ChessLabel label = chessBoard.getChessLabel()[move.getX()][move.getY()];
        label.setClick(false);
        label.setImage(null);
        label.repaint();
        recordWindow.removeRecord();
        step--;
        closeEffect();
        blinkLast();
        notifyListener();
    }

    /**
     * 自动打谱 / 停止打谱；已在末手时再次开启会从第 0 手重播
     */
    public void toggleAuto() {
        if (!active) {
            return;
        }
        if (isAutoPlaying()) {
            stopAuto();
            notifyListener();
            return;
        }
        if (step >= moves.size()) {
            rewind();
        }
        autoTimer.start();
        notifyListener();
    }

    /**
     * 定时器回调：自动前进一步，到末手自动停止
     */
    private void autoStep() {
        if (!active || !canNext()) {
            stopAuto();
            notifyListener();
            return;
        }
        advance();
    }

    /**
     * 显示下一手：落子画面 + 闪烁特效 + 落子音效 + 棋谱记录
     */
    private void advance() {
        step++;
        ChessProperties move = moves.get(step - 1);
        ChessLabel label = chessBoard.getChessLabel()[move.getX()][move.getY()];
        label.paintForRecordProperties(step - 1, move);
        closeEffect();
        chessEffect = new ChessEffect(label);
        chessEffect.start();
        playMoveSound();
        recordWindow.appendReplayRecord(step, move);
        if (step >= moves.size()) {
            stopAuto();
        }
        notifyListener();
    }

    /**
     * 回到空盘第 0 手（用于末手后重新打谱）
     */
    private void rewind() {
        closeEffect();
        step = 0;
        clearBoard();
        recordWindow.clearAllRecord();
    }

    /**
     * 让当前最后一手闪烁（上一步后特效转移到新的最后一手）
     */
    private void blinkLast() {
        if (step <= 0) {
            return;
        }
        ChessProperties last = moves.get(step - 1);
        ChessLabel label = chessBoard.getChessLabel()[last.getX()][last.getY()];
        chessEffect = new ChessEffect(label);
        chessEffect.start();
    }

    private void clearBoard() {
        ChessLabel[][] labels = chessBoard.getChessLabel();
        for (int i = 0; i < labels.length; i++) {
            for (int j = 0; j < labels[i].length; j++) {
                labels[i][j].reset();
            }
        }
        chessBoard.repaint();
    }

    private void closeEffect() {
        if (chessEffect != null) {
            chessEffect.close();
            chessEffect = null;
        }
    }

    private void stopAuto() {
        if (autoTimer.isRunning()) {
            autoTimer.stop();
        }
    }

    private void playMoveSound() {
        if (chessCtrl != null) {
            chessCtrl.playChessSound();
        }
    }

    private void notifyListener() {
        if (listener != null) {
            listener.onReplayStateChanged();
        }
    }
}
