package com.efun.gobang.control;

import com.efun.gobang.ui.dialog.AppDialogs;
import com.efun.gobang.ai.AIController;
import com.efun.gobang.ai.PatternAnalyzer;
import com.efun.gobang.animation.ChessEffect;
import com.efun.gobang.animation.WinLineAnimation;
import com.efun.gobang.animation.ResultStampAnimation;
import com.efun.gobang.ui.factory.ComponentFactory;
import com.efun.gobang.ui.GobangPanel;
import com.efun.gobang.ui.LeftPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import com.efun.gobang.constant.GameConst;
import com.efun.gobang.media.Audio;
import com.efun.gobang.record.ChessProperties;
import com.efun.gobang.record.ChessRecord;
import com.efun.gobang.ui.chessboard.ChessBoard;
import com.efun.gobang.ui.chessboard.ChessLabel;
import com.efun.gobang.ui.constant.ViewConst;
import com.efun.gobang.ui.popwin.ChessRecordWindow;
import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.util.ChessUtil;

import java.awt.Point;
import java.util.List;

public class ChessCtrl {
    private final ChessRecord chessRecord;
    private final ChessBoard chessBoard;
    private final ChessRecordWindow recordWindow;
    private ChessEffect chessEffect = null;
    private AIController aiController = null;
    private Audio chessSound = null;
    private ReplayController replayController;
    private final Timer timeDisplayTimer = new Timer(1000, e -> updateTimeDisplay());
    
    public void setAiController(AIController aiController) {
        this.aiController = aiController;
    }
    
    public void setReplayController(ReplayController replayController) {
        this.replayController = replayController;
    }

    public void updateControlButton() {
        updateTimeDisplay();
        GobangPanel panel = ComponentFactory.getExistingGobangPanel();
        if (panel != null && panel.getControlPanel() != null) panel.getControlPanel().updateControlPanel();
    }

    private void updateTimeDisplay() {
        LeftPanel left = ComponentFactory.getExistingLeftPanel();
        if (!chessRecord.isTimerRunning() || left == null) timeDisplayTimer.stop();
        else if (!timeDisplayTimer.isRunning()) timeDisplayTimer.start();
        if (left != null) left.updateTime(chessRecord.getBlackTime(), chessRecord.getWhiteTime());
    }

    private void refreshView() {
        LeftPanel left = ComponentFactory.getExistingLeftPanel();
        if (left != null) left.refreshForMode();
        GobangPanel panel = ComponentFactory.getExistingGobangPanel();
        if (panel != null) {
            panel.getTitlePanel().updateModeBtn();
            panel.getControlPanel().updateModeDisplay();
        }
        updateControlButton();
    }

    private void exitReplay() {
        if (replayController != null && replayController.isActive()) {
            replayController.exitReplay();
            GobangPanel panel = ComponentFactory.getExistingGobangPanel();
            if (panel != null) panel.showControlPanel();
        }
    }

    private void cancelCurrentActivity() {
        chessRecord.stopTimer();
        timeDisplayTimer.stop();
        if (aiController != null) aiController.newGame();
        closeChessEffect();
        ResultStampAnimation.cancel();
        WinLineAnimation.cancel();
    }

    private void rebuildBoard() {
        if (chessBoard != null) chessBoard.createChessBoardByRecord();
        if (recordWindow != null) recordWindow.reloadRecords();
    }

    public void newGame() {
        newGame(chessRecord.getPlayerSide());
    }

    /** 开局时提交执棋选择，避免结束后的选择改变上一局身份。 */
    public void newGame(int playerSide) {
        requireEdt();
        if (playerSide != GameConst.CHESS_BLACK && playerSide != GameConst.CHESS_WHITE) {
            throw new IllegalArgumentException("玩家执棋方必须是黑方或白方");
        }
        exitReplay();
        cancelCurrentActivity();
        chessRecord.setPlayerSide(playerSide);
        chessRecord.resetGame(true);
        syncPlayerSideSelection();
        rebuildBoard();
        resume();
    }

    public void pause() {
        requireEdt();
        if (chessRecord.getStatus() != GameConst.STATE_START) return;
        chessRecord.setStatus(GameConst.STATE_PAUSE);
        chessRecord.stopTimer();
        if (aiController != null) aiController.pause();
        updateControlButton();
    }

    public void resume() {
        requireEdt();
        if (chessRecord.getStatus() == GameConst.STATE_END) return;
        chessRecord.setStatus(GameConst.STATE_START);
        chessRecord.startTimer();
        refreshView();
        if (chessRecord.isAITurn() && aiController != null) aiController.makeMove();
    }

    /** 主动结束保留棋面和棋谱，便于复盘。 */
    public void endGame() {
        requireEdt();
        if (chessRecord.getStatus() == GameConst.STATE_END) return;
        chessRecord.setStatus(GameConst.STATE_END);
        cancelCurrentActivity();
        refreshView();
    }

    /** UI 完成确认后调用；进行中和暂停的棋局均终止并清空。 */
    public void changeMode(int targetMode) {
        requireEdt();
        if (targetMode != GameConst.MODE_AI && targetMode != GameConst.MODE_PERSONAL) {
            throw new IllegalArgumentException("不支持的对战模式");
        }
        if (targetMode == chessRecord.getMode()) return;
        exitReplay();
        boolean playing = chessRecord.getStatus() != GameConst.STATE_END;
        cancelCurrentActivity();
        if (playing) {
            chessRecord.setStatus(GameConst.STATE_END);
            chessRecord.resetGame(false);
        }
        chessRecord.setMode(targetMode);
        rebuildBoard();
        refreshView();
    }

    /** 仅提交后台读取且校验通过的存档，保留当前单例的引用。 */
    public void applyLoadedRecord(ChessRecord loaded) {
        requireEdt();
        java.util.Objects.requireNonNull(loaded, "棋局不能为空");
        exitReplay();
        cancelCurrentActivity();
        ChessRecord.setChessRecord(loaded);
        syncPlayerSideSelection();
        rebuildBoard();
        if (chessRecord.getStatus() == GameConst.STATE_START) resume();
        else refreshView();
    }

    private void syncPlayerSideSelection() {
        GobangPanel panel = ComponentFactory.getExistingGobangPanel();
        if (panel != null) panel.getControlPanel().syncPlayerSideSelection();
    }

    private static void requireEdt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("对局操作必须在 EDT 上执行");
        }
    }

    public ChessCtrl(ChessRecord record, ChessBoard board, ChessRecordWindow window) {
        this.chessRecord = record;
        this.chessBoard = board;
        this.recordWindow = window;
        initChessSound();
    }

    /**
     * 初始化落子音效
     */
    private void initChessSound() {
        try {
            chessSound = new Audio(ViewConst.SOUND_CHESS);
        } catch (Exception e) {
            // 音效文件加载失败时不影响游戏
        }
    }

    /**
     * 关闭当前落子特效（终局、复盘时停止棋子闪烁）
     */
    public void closeChessEffect() {
        if (chessEffect != null) {
            chessEffect.close();
            chessEffect = null;
        }
    }

    /**
     * 播放落子音效（复盘重现落子时复用）
     */
    public void playChessSound() {
        if (chessSound != null && GlobalParams.sound) {
            try {
                chessSound.play();
            } catch (Exception e) {
                // 播放失败不影响游戏
            }
        }
    }
    
    /**
     * 该位置是否已经落子
     */
    public boolean isExist(int x, int y) {
        return chessRecord.getChess(x, y) != GameConst.CHESS_NULL;
    }

    /**
     * 结算当前回合用时，再切换行棋方；计时原本开启时为下一方重新计时
     */
    public void setChessParams() {
        int chessType = chessRecord.getChessType() == GameConst.CHESS_BLACK ? GameConst.CHESS_WHITE : GameConst.CHESS_BLACK;
        boolean running = chessRecord.isTimerRunning();
        chessRecord.stopTimer();
        chessRecord.setChessType(chessType);
        if (running) chessRecord.startTimer();
    }

    /**
     * 获取当前下子的棋子图片
     */
    public String getChessImg() {
        return chessRecord.getChessType() == GameConst.CHESS_WHITE ? ViewConst.IMG_WHITE : ViewConst.IMG_BLACK;
    }

    /**
     * 在指定位置落子
     */
    public void chess(int x, int y) {
        if (x < 0 || x >= 15 || y < 0 || y >= 15) return;
        if (chessRecord.getStatus() != GameConst.STATE_START) return;
        if (chessRecord.getChess(x, y) != GameConst.CHESS_NULL) return;
        if (chessEffect != null) chessEffect.close();
        
        int currentChessType = chessRecord.getChessType();
        
        if (GlobalParams.ban && currentChessType == GameConst.CHESS_BLACK) {
            String banType = getBanType(x, y);
            if (banType != null) {
                AppDialogs.message(com.efun.gobang.ui.factory.ComponentFactory.getGobang(), "禁手", banType + "，无法落子！", AppDialogs.Kind.WARNING);
                return;
            }
        }
        String currentImg = currentChessType == GameConst.CHESS_WHITE ? ViewConst.IMG_WHITE : ViewConst.IMG_BLACK;
        
        ChessLabel[][] chess = chessBoard.getChessLabel();
        chess[x][y].setClick(true);
        chess[x][y].setImage(currentImg);
        chessEffect = new ChessEffect(chess[x][y]);
        chessEffect.start();
        chessRecord.setChess(x, y, currentChessType);
        ChessProperties cp = new ChessProperties();
        cp.setX(x);
        cp.setY(y);
        cp.setType(currentChessType);
        chessRecord.addChess(cp);
        chess[x][y].repaint();
        Object[] records = recordWindow.getRecord(x, y, chess[x][y]);
        recordWindow.addRecord(records);
        playChessSound();
        
        List<Point> winLine = ChessUtil.findWinLine(chessRecord.getCHESS(), x, y, currentChessType);
        if (winLine != null) {
            chessRecord.setStatus(GameConst.STATE_END);
            chessRecord.setWinner(currentChessType);
            chessRecord.stopTimer();
            if (chessEffect != null) {
                chessEffect.close();
                chessEffect = null;
            }
            
            updateControlButton();
            com.efun.gobang.ui.factory.ComponentFactory.getLeftPanel().hideResultForAnimation();
            WinLineAnimation.prepare(winLine);
            com.efun.gobang.animation.ResultStampAnimation.play();
            return;
        }

        // 五连优先于满盘判和；否则最后一手成五也会被误判为和棋。
        if (chessRecord.getChessSum() >= 15 * 15) {
            finishWithoutWinLine(GameConst.CHESS_NULL);
            return;
        }
        
        setChessParams();
        
        if (chessRecord.getStatus() == GameConst.STATE_START) {
            chessRecord.startTimer();
        }
        
        if (chessRecord.isAITurn() && aiController != null) {
            aiController.makeMove();
        }
        updateControlButton();
    }

    /**
     * 移除指定位置棋子
     */
    public void removeChess(int x, int y) {
        if (chessEffect != null) {
            chessEffect.close();
            chessEffect = null;
        }
        ChessLabel[][] label = chessBoard.getChessLabel();
        label[x][y].setClick(false);
        label[x][y].setImage(null);
        setChessParams();
        chessRecord.setChess(x, y, GameConst.CHESS_NULL);
        chessRecord.removeChess();
        label[x][y].repaint();
        recordWindow.removeRecord();
    }

    /** 满盘和棋或无合法手终局，没有可供播放的五连线。 */
    public void finishWithoutWinLine(int winner) {
        chessRecord.setStatus(GameConst.STATE_END);
        chessRecord.setWinner(winner);
        chessRecord.stopTimer();
        closeChessEffect();
        updateControlButton();
        if (winner == GameConst.CHESS_NULL && chessRecord.getChessSum() >= 15 * 15) {
            com.efun.gobang.ui.factory.ComponentFactory.getLeftPanel().hideResultForAnimation();
            com.efun.gobang.animation.ResultStampAnimation.play();
            return;
        }
        com.efun.gobang.ui.GobangFrame parent;
        try {
            parent = com.efun.gobang.ui.factory.ComponentFactory.getGobang();
        } catch (IllegalStateException ignored) {
            // 未创建窗口时只更新终局状态，不让可选通知使对局退回暂停。
            return;
        }
        try {
            if (parent != null && parent.isShowing()) {
                com.efun.gobang.ui.factory.ComponentFactory.getLeftPanel().updateResult();
                com.efun.gobang.ui.base.Toast.show(parent,
                        winner == GameConst.CHESS_NULL ? "棋盘已满，和棋" : "无合法落子，对局结束");
            }
        } catch (java.awt.HeadlessException ignored) {
            // 无窗口测试仍完成棋局状态更新。
        }
    }

    /** 当前玩家主动认输；人机模式始终由玩家认输，双人模式由当前行棋方认输。 */
    public void resign() {
        int status = chessRecord.getStatus();
        if (status != GameConst.STATE_START && status != GameConst.STATE_PAUSE) return;

        int loser = chessRecord.getMode() == GameConst.MODE_AI
                ? chessRecord.getPlayerSide() : chessRecord.getChessType();
        int winner = loser == GameConst.CHESS_BLACK ? GameConst.CHESS_WHITE : GameConst.CHESS_BLACK;
        chessRecord.setStatus(GameConst.STATE_END);
        chessRecord.setWinner(winner);
        chessRecord.stopTimer();
        if (aiController != null) aiController.newGame();
        closeChessEffect();
        updateControlButton();

        try {
            com.efun.gobang.ui.factory.ComponentFactory.getGobang();
            com.efun.gobang.ui.factory.ComponentFactory.getLeftPanel().hideResultForAnimation();
            com.efun.gobang.animation.ResultStampAnimation.play();
        } catch (IllegalStateException | java.awt.HeadlessException ignored) {
            // 无窗口测试仍保留已确定的终局状态。
        }
    }

    /**
     * 悔棋：人机模式退回双方各一手，双人模式退回一手
     */
    public void chessRetract() {
        int status = chessRecord.getStatus();
        if (status != GameConst.STATE_START && status != GameConst.STATE_PAUSE) return;
        if (aiController != null && aiController.isThinking()) return;
        if (chessRecord.getChessSum() == 0) return;

        if (chessRecord.getMode() == GameConst.MODE_AI) {
            if (chessRecord.getChessSum() < 2) return;
            ChessProperties lastChess = chessRecord.getLastChess();
            if (lastChess != null) {
                removeChess(lastChess.getX(), lastChess.getY());
            }
            lastChess = chessRecord.getLastChess();
            if (lastChess != null) {
                removeChess(lastChess.getX(), lastChess.getY());
            }
        } else {
            ChessProperties lastChess = chessRecord.getLastChess();
            if (lastChess != null) {
                removeChess(lastChess.getX(), lastChess.getY());
            }
        }
        blinkLastChess();
        updateControlButton();
    }

    /**
     * 让当前最新一手棋闪烁（悔棋、导入棋局重建棋面后特效转移到最后一手）
     */
    public void blinkLastChess() {
        ChessProperties lastChess = chessRecord.getLastChess();
        if (lastChess == null) return;
        ChessLabel label = chessBoard.getChessLabel()[lastChess.getX()][lastChess.getY()];
        chessEffect = new ChessEffect(label);
        chessEffect.start();
    }

    /**
     * 判断是否为禁手，返回禁手类型
     * @return 禁手类型字符串（"三三禁手"、"四四禁手"、"长连禁手"），非禁手返回null
     */
    public String getBanType(int x, int y) {
        return PatternAnalyzer.banType(snapshotCells(), x, y);
    }

    /** 将真实棋盘快照为搜索/AI 共用的 byte[225]。 */
    private byte[] snapshotCells() {
        byte[] cells = new byte[15 * 15];
        for (int x = 0; x < 15; x++) {
            for (int y = 0; y < 15; y++) {
                cells[x * 15 + y] = (byte) chessRecord.getChess(x, y);
            }
        }
        return cells;
    }

    /**
     * 判断某位置落黑子是否为禁手
     */
    public boolean isForbiddenForBlack(int x, int y) {
        if (!GlobalParams.ban) return false;
        if (chessRecord.getChess(x, y) != GameConst.CHESS_NULL) return false;
        return getBanType(x, y) != null;
    }
    
}
