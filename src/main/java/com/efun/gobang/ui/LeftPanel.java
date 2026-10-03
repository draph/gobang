package com.efun.gobang.ui;

import com.efun.gobang.app.AppContext;
import com.efun.gobang.constant.GameConst;
import com.efun.gobang.control.ReplayController;
import com.efun.gobang.record.ChessRecord;
import com.efun.gobang.ui.constant.ViewConst;
import com.efun.gobang.ui.chessboard.InfoPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Component;
import java.awt.Graphics2D;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

public class LeftPanel extends JPanel {
    /** 大印开始淡出时，小印的出现时长 */
    private static final int APPEAR_MS = 100;

    private InfoPanel opponentPanel;
    private InfoPanel ownPanel;
    private boolean resultRevealed = true;
    private boolean hiddenForAnimation;
    private float appearK = 1f;
    private long appearStartNanos;
    private final javax.swing.Timer appearTimer = new javax.swing.Timer(16, e -> tickAppear());

    public LeftPanel() {
        createPanel();
        refreshForMode();
    }

    private void createPanel() {
        opponentPanel = new InfoPanel(GameConst.OPPONENT);
        opponentPanel.setPicChessColor(ViewConst.IMG_USER_WHITE);

        ownPanel = new InfoPanel(GameConst.OWN);
        ownPanel.setPicChessColor(ViewConst.IMG_USER_BLACK);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setBorder(BorderFactory.createEmptyBorder(30, 0, 0, 0));
        top.add(opponentPanel, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 0, 30, 0));
        bottom.add(ownPanel, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        add(top, BorderLayout.NORTH);
        add(bottom, BorderLayout.SOUTH);

        setOpaque(false);
        setPreferredSize(new Dimension(100, ViewConst.GOBANG_HEIGHT));
    }

    /**
     * 按当前模式刷新双方名称与胜负显示（切换模式、导入棋局后调用）
     */
    public void refreshForMode() {
        ChessRecord record = ChessRecord.getInstance();
        boolean isAI = record.getMode() == GameConst.MODE_AI;
        boolean ownBlack = !isAI || record.getPlayerSide() == GameConst.CHESS_BLACK;
        opponentPanel.setName(isAI ? "电脑" : "白方");
        ownPanel.setName(isAI ? "我" : "黑方");
        opponentPanel.setPicChessColor(ownBlack ? ViewConst.IMG_USER_WHITE : ViewConst.IMG_USER_BLACK);
        ownPanel.setPicChessColor(ownBlack ? ViewConst.IMG_USER_BLACK : ViewConst.IMG_USER_WHITE);
        updateTime(record.getBlackTime(), record.getWhiteTime());
        updateResult();
        updateTurn();
    }

    /**
     * 刷新当前回合显示：轮到谁下，谁那栏就显示"思考中"
     */
    public void updateTurn() {
        if (opponentPanel == null || ownPanel == null) {
            return;
        }
        ChessRecord record = ChessRecord.getInstance();
        int status = record.getStatus();
        boolean replaying = false;
        try {
            ReplayController replayController = AppContext.getInstance().getReplayController();
            replaying = replayController != null && replayController.isActive();
        } catch (Exception e) {
        }
        boolean playing = !replaying
                && (status == GameConst.STATE_START || status == GameConst.STATE_PAUSE);
        boolean ownTurn = record.getChessType() == (record.getMode() == GameConst.MODE_AI
                ? record.getPlayerSide() : GameConst.CHESS_BLACK);
        opponentPanel.setThinking(playing && !ownTurn);
        ownPanel.setThinking(playing && ownTurn);
    }

    /** 按双方实际棋色刷新常驻小印，沿用棋盘大印的揭晓时序。 */
    public void updateResult() {
        ChessRecord record = ChessRecord.getInstance();
        boolean show = resultRevealed && !ResultArt.outcomeText().isEmpty();
        int ownSide = record.getMode() == GameConst.MODE_AI
                ? record.getPlayerSide() : GameConst.CHESS_BLACK;
        ownPanel.setResult(show ? resultForSide(record, ownSide) : "");
        opponentPanel.setResult(show ? resultForSide(record,
                ownSide == GameConst.CHESS_BLACK ? GameConst.CHESS_WHITE : GameConst.CHESS_BLACK) : "");
        repaintResults();
    }

    private String resultForSide(ChessRecord record, int side) {
        return record.getWinner() == GameConst.CHESS_NULL ? "平"
                : record.getWinner() == side ? "胜" : "负";
    }

    /**
     * 结束动效开始前隐藏常驻印，避免动画期间左栏提前出现静态结果
     */
    public void hideResultForAnimation() {
        hiddenForAnimation = true;
        resultRevealed = false;
        updateResult();
    }

    /**
     * 显示常驻小印；正常终局动画中与大印开始淡出同时触发，用 100ms 缩放并淡入
     */
    public void revealResult() {
        resultRevealed = true;
        boolean animate = hiddenForAnimation;
        hiddenForAnimation = false;
        updateResult();
        if (animate && !ResultArt.outcomeText().isEmpty()) {
            appearK = 0f;
            appearStartNanos = System.nanoTime();
            appearTimer.restart();
        } else {
            appearK = 1f;
            appearTimer.stop();
        }
        updateResultProgress();
    }

    private void tickAppear() {
        long t = (System.nanoTime() - appearStartNanos) / 1_000_000L;
        appearK = Math.min(1f, t / (float) APPEAR_MS);
        updateResultProgress();
        if (appearK >= 1f) {
            appearTimer.stop();
        }
    }

    private void updateResultProgress() {
        ownPanel.setResultProgress(appearK);
        opponentPanel.setResultProgress(appearK);
        repaintResults();
    }

    public void setResultOverlayEnabled(boolean enabled) {
        ownPanel.setResultOverlayEnabled(enabled);
        opponentPanel.setResultOverlayEnabled(enabled);
        repaintResults();
    }

    public void paintResults(Graphics2D g, Component canvas, float centerX) {
        opponentPanel.paintResult(g, canvas, centerX);
        ownPanel.paintResult(g, canvas, centerX);
    }

    private void repaintResults() {
        // 结果可能超出左栏边界；父面板需重绘整个覆盖区域以清除旧帧。
        if (getParent() != null) {
            getParent().repaint();
        } else {
            repaint();
        }
    }

    /**
     * 更新双方用时显示
     * @param blackTime 黑棋用时（毫秒）
     * @param whiteTime 白棋用时（毫秒）
     */
    public void updateTime(long blackTime, long whiteTime) {
        boolean ownBlack = ChessRecord.getInstance().getMode() != GameConst.MODE_AI
                || ChessRecord.getInstance().getPlayerSide() == GameConst.CHESS_BLACK;
        ownPanel.setTimeLabel(ChessRecord.formatTime(ownBlack ? blackTime : whiteTime));
        opponentPanel.setTimeLabel(ChessRecord.formatTime(ownBlack ? whiteTime : blackTime));
    }

    /**
     * 重置时间显示
     */
    public void resetTime() {
        ownPanel.setTimeLabel("00:00");
        opponentPanel.setTimeLabel("00:00");
    }

}
