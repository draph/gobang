package com.efun.gobang.ui;

import com.efun.gobang.ui.dialog.AppDialogs;
import com.efun.gobang.ui.dialog.ChessFileDialog;
import com.efun.gobang.ai.AIController;
import com.efun.gobang.app.AppContext;
import com.efun.gobang.constant.GameConst;
import com.efun.gobang.control.ChessCtrl;
import com.efun.gobang.control.ReplayController;
import com.efun.gobang.record.ChessRecord;
import com.efun.gobang.record.ChessRecordPersistence;
import com.efun.gobang.ui.base.MenuButton;
import com.efun.gobang.ui.base.MenuButton.Variant;
import com.efun.gobang.ui.base.PanelDivider;
import com.efun.gobang.ui.base.PlayerSideSelector;
import com.efun.gobang.ui.base.Toast;
import com.efun.gobang.ui.base.VectorIcon;
import com.efun.gobang.ui.constant.ViewConst;
import com.efun.gobang.ui.factory.ComponentFactory;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.io.File;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * 右侧操作面板：透明背景承载模式标题与操作按钮（新局、悔棋、暂停/继续、认输、结束对局），
 * 直接透出窗口背景图，与左侧面板风格一致。
 * @author efun
 *
 */
@lombok.extern.slf4j.Slf4j
@SuppressWarnings("serial")
public class ControlPanel extends JPanel {
    private static final Color CAPTION_COLOR = new Color(0x80, 0x80, 0x80);
    private static final Color TITLE_COLOR = new Color(0x33, 0x33, 0x33);
    private static final int BUTTON_WIDTH = 108;
    private static final int BUTTON_HEIGHT = 34;

    private JLabel titleLab = new JLabel("\u4eba\u673a\u5bf9\u6218");            //人机对战
    private final PlayerSideSelector sideSelector = new PlayerSideSelector(ChessRecord.getInstance().getPlayerSide());
    private MenuButton newGameBtn;                                               //新局
    private MenuButton undoBtn;                                                  //悔棋
    private MenuButton pauseBtn;                                                 //暂停/继续
    private MenuButton resignBtn;                                                //认输
    private MenuButton endBtn;                                                   //结束对局
    private MenuButton replayBtn;                                                //复盘
    private MenuButton saveBtn;                                                  //保存棋局
    private MenuButton loadBtn;                                                  //导入棋局
    private File saveDir;
    private boolean loadingRecord;

    public ControlPanel(){
        createPanel();
        addAction();
        updateModeDisplay();
        updateControlPanel();
        Dimension size = new Dimension(145, ViewConst.GOBANG_HEIGHT);
        setSize(size);
        setPreferredSize(size);
        setMaximumSize(size);
        setMinimumSize(size);
        setOpaque(false);
    }

    private void createPanel(){
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(26, 16, 16, 16));

        JLabel captionLab = new JLabel("\u5bf9\u6218\u6a21\u5f0f");               //对战模式
        captionLab.setFont(new Font("宋体", Font.PLAIN, 12));
        captionLab.setForeground(CAPTION_COLOR);
        captionLab.setAlignmentX(CENTER_ALIGNMENT);

        titleLab.setFont(new Font("华文行楷", Font.PLAIN, 24));
        titleLab.setForeground(TITLE_COLOR);
        titleLab.setAlignmentX(CENTER_ALIGNMENT);

        JPanel divider = new PanelDivider();

        newGameBtn = createButton("\u65b0\u5c40", VectorIcon.Glyph.PLAY, Variant.PRIMARY, "开始新对局");       //新局
        undoBtn = createButton("\u6094\u68cb", VectorIcon.Glyph.UNDO, Variant.SECONDARY, "撤销上一步");          //悔棋
        pauseBtn = createButton("\u6682\u505c", VectorIcon.Glyph.PAUSE, Variant.SECONDARY, "暂停对局");          //暂停
        resignBtn = createButton("认输", VectorIcon.Glyph.FLAG, Variant.DANGER, "主动认输，判对方获胜");
        endBtn = createButton("\u7ed3\u675f", VectorIcon.Glyph.STOP, Variant.DANGER, "终止当前对局");           //结束
        replayBtn = createButton("\u590d\u76d8", VectorIcon.Glyph.REPLAY, Variant.PRIMARY, "回放本局对弈过程");   //复盘

        add(Box.createVerticalStrut(8));
        add(captionLab);
        add(Box.createVerticalStrut(2));
        add(titleLab);
        add(Box.createVerticalStrut(12));
        add(divider);
        add(Box.createVerticalStrut(20));
        add(sideSelector);
        add(newGameBtn);
        add(Box.createVerticalStrut(10));
        add(undoBtn);
        add(Box.createVerticalStrut(10));
        add(pauseBtn);
        add(Box.createVerticalStrut(10));
        add(resignBtn);
        add(Box.createVerticalStrut(10));
        add(endBtn);
        add(Box.createVerticalStrut(10));
        add(replayBtn);
        add(Box.createVerticalGlue());

        add(new PanelDivider());
        add(Box.createVerticalStrut(10));
        JLabel saveCaptionLab = new JLabel("\u68cb\u5c40\u5b58\u6863");          //棋局存档
        saveCaptionLab.setFont(new Font("宋体", Font.PLAIN, 12));
        saveCaptionLab.setForeground(CAPTION_COLOR);
        saveCaptionLab.setAlignmentX(CENTER_ALIGNMENT);
        add(saveCaptionLab);
        add(Box.createVerticalStrut(8));
        add(createSaveRow());
        add(Box.createVerticalStrut(6));
    }

    private JPanel createSaveRow() {
        saveBtn = new MenuButton("\u4fdd\u5b58", VectorIcon.Glyph.SAVE, 52, 30, Variant.SECONDARY, 14, 4, 12f);   //保存
        saveBtn.setToolTipText("保存棋局");
        loadBtn = new MenuButton("\u5bfc\u5165", VectorIcon.Glyph.FOLDER, 52, 30, Variant.SECONDARY, 14, 4, 12f); //导入
        loadBtn.setToolTipText("导入棋局");

        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setAlignmentX(CENTER_ALIGNMENT);
        row.setMaximumSize(new Dimension(108, 30));
        row.add(saveBtn);
        row.add(Box.createHorizontalStrut(4));
        row.add(loadBtn);
        return row;
    }

    private MenuButton createButton(String text, VectorIcon.Glyph glyph, Variant variant, String tip) {
        MenuButton button = new MenuButton(text, glyph, BUTTON_WIDTH, BUTTON_HEIGHT, variant);
        button.setToolTipText(tip);
        button.setAlignmentX(CENTER_ALIGNMENT);
        return button;
    }

    public void syncPlayerSideSelection() {
        sideSelector.setSide(ChessRecord.getInstance().getPlayerSide());
    }

    public void updateModeDisplay() {
        if (ChessRecord.getInstance().getMode() == GameConst.MODE_AI) {
            titleLab.setText("\u4eba\u673a\u5bf9\u6218");
        } else {
            titleLab.setText("\u53cc\u4eba\u5bf9\u6218");
        }
    }

    /**
     * 根据对局状态刷新按钮的可用性与暂停按钮文案：
     * 新局始终可用；暂停或继续、认输、结束在进行中或暂停时可用；
     * 悔棋还需已有落子且 AI 不在思考；
     * 复盘仅终局且有棋谱时显示。
     */
    public void updateControlPanel() {
        ChessRecord record = ChessRecord.getInstance();
        int currentStatus = record.getStatus();
        boolean playing = currentStatus == GameConst.STATE_START || currentStatus == GameConst.STATE_PAUSE;

        AIController aiController = AppContext.getInstance().getAiController();
        boolean aiThinking = aiController != null && aiController.isThinking();

        var replay = AppContext.getInstance().getReplayController();
        sideSelector.updateAvailability(record.getMode() == GameConst.MODE_AI, playing,
                replay != null && replay.isActive());
        newGameBtn.setEnabled(true);
        resignBtn.setEnabled(playing);
        endBtn.setEnabled(playing);
        pauseBtn.setEnabled(playing);
        if (currentStatus == GameConst.STATE_PAUSE) {
            pauseBtn.setText("\u7ee7\u7eed");                                    //继续
            pauseBtn.setGlyph(VectorIcon.Glyph.PLAY);
            pauseBtn.setToolTipText("继续对局");
        } else {
            pauseBtn.setText("\u6682\u505c");                                    //暂停
            pauseBtn.setGlyph(VectorIcon.Glyph.PAUSE);
            pauseBtn.setToolTipText("暂停对局");
        }
        undoBtn.setEnabled(playing && record.getChessSum() > 0 && !aiThinking);
        saveBtn.setEnabled(record.getChessSum() > 0);

        boolean canReplay = currentStatus == GameConst.STATE_END && record.getChessSum() > 0;
        replayBtn.setVisible(canReplay);
        replayBtn.setEnabled(canReplay);

        // 按钮更新时同步刷新左栏的当前回合显示。
        var left = ComponentFactory.getExistingLeftPanel();
        if (left != null) left.updateTurn();
    }

    private void addAction() {
        newGameBtn.addActionListener(e -> {
            ChessRecord record = ChessRecord.getInstance();
            if (isPlaying(record) && !confirm("当前对局正在进行，重新开始将结束本局，是否继续？", "重新开始", AppDialogs.Action.RESTART)) return;
            runGameAction(() -> {
                if (record.getMode() == GameConst.MODE_AI) controller().newGame(sideSelector.getSide());
                else controller().newGame();
            });
        });
        undoBtn.addActionListener(e -> runGameAction(() -> controller().chessRetract()));
        pauseBtn.addActionListener(e -> runGameAction(() -> {
            if (ChessRecord.getInstance().getStatus() == GameConst.STATE_PAUSE) controller().resume();
            else controller().pause();
        }));
        endBtn.addActionListener(e -> {
            if (confirm("确定要终止当前对局吗？", "确认终止", AppDialogs.Action.END)) runGameAction(() -> controller().endGame());
        });
        resignBtn.addActionListener(e -> {
            ChessRecord record = ChessRecord.getInstance();
            if (!isPlaying(record)) return;
            String loser = record.getMode() == GameConst.MODE_AI ? "你"
                    : record.getChessType() == GameConst.CHESS_BLACK ? "黑方" : "白方";
            if (confirm("确定要由" + loser + "认输吗？", "确认认输", AppDialogs.Action.RESIGN)) runGameAction(() -> controller().resign());
        });
        replayBtn.addActionListener(e -> runGameAction(() -> {
            ReplayController replay = AppContext.getInstance().getReplayController();
            if (replay == null) throw new IllegalStateException("复盘控制器未初始化");
            replay.enterReplay();
            if (replay.isActive()) ComponentFactory.getGobangPanel().showReplayPanel();
        }));
        saveBtn.addActionListener(e -> callSave());
        loadBtn.addActionListener(e -> callLoad());
    }

    private static ChessCtrl controller() {
        return java.util.Objects.requireNonNull(AppContext.getInstance().getChessCtrl(), "对局控制器未初始化");
    }

    private static boolean isPlaying(ChessRecord record) {
        return record.getStatus() == GameConst.STATE_START || record.getStatus() == GameConst.STATE_PAUSE;
    }

    private boolean confirm(String message, String title, AppDialogs.Action action) {
        return AppDialogs.confirm(ComponentFactory.getGobang(), title, message, action,
                switch (action) {
                    case RESTART -> "重新开始";
                    case END -> "终止对局";
                    case RESIGN -> "认输";
                    default -> "继续";
                }, "取消");
    }

    private void runGameAction(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            reportActionFailure(e);
        }
        updateControlPanel();
    }

    private void reportActionFailure(Throwable failure) {
        log.error("对局操作失败", failure);
        ChessRecord record = ChessRecord.getInstance();
        record.stopTimer();
        if (record.getStatus() == GameConst.STATE_START) record.setStatus(GameConst.STATE_PAUSE);
        AppDialogs.message(ComponentFactory.getGobang(), "对局操作", "操作失败，请重试；详情已记录到日志", AppDialogs.Kind.ERROR);
    }

    /**
     * 保存棋局到 save 目录
     */
    private void callSave() {
        checkSaveDir();
        File selected = ChessFileDialog.chooseSave(ComponentFactory.getGobang(), saveDir);
        if (selected == null) return;
        if (ChessRecordPersistence.getInstance().save(selected.getPath())) {
            Toast.show(ComponentFactory.getGobang(), "棋局已保存");
        } else {
            AppDialogs.message(ComponentFactory.getGobang(), "保存棋局", "棋局保存失败", AppDialogs.Kind.ERROR);
        }
    }

    /**
     * 导入棋局：进行中会先确认，读档后重建棋盘、棋谱与各项显示
     */
    private void callLoad() {
        checkSaveDir();
        ChessRecord record = ChessRecord.getInstance();
        int status = record.getStatus();
        if (status == GameConst.STATE_START || status == GameConst.STATE_PAUSE) {
            boolean confirm = AppDialogs.confirm(ComponentFactory.getGobang(), "导入棋局", "导入棋局将结束当前对局，是否继续？", AppDialogs.Action.IMPORT, "导入棋局", "取消");
            if (!confirm) {
                return;
            }
        }
        File selected = ChessFileDialog.chooseOpen(ComponentFactory.getGobang(), saveDir);
        if (selected == null) return;
        applyLoadedRecord(selected.getPath());
    }

    private void checkSaveDir() {
        saveDir = new File("save");
        if (!saveDir.exists()) {
            saveDir.mkdirs();
        }
    }

    static File withSaveExtension(File selected) {
        return selected.getName().endsWith(".save") ? selected
                : new File(selected.getParentFile(), selected.getName() + ".save");
    }

    private void applyLoadedRecord(String path) {
        if (loadingRecord) return;
        loadingRecord = true;
        ChessRecord record = ChessRecord.getInstance();
        long revision = record.getRevision();
        int status = record.getStatus();
        int mode = record.getMode();
        int side = record.getPlayerSide();
        new javax.swing.SwingWorker<ChessRecord, Void>() {
            @Override protected ChessRecord doInBackground() throws Exception {
                return ChessRecordPersistence.getInstance().readValidated(path);
            }
            @Override protected void done() {
                loadingRecord = false;
                try {
                    ChessRecord loaded = get();
                    // 验证期间用户开新局、切模式、落子或进入复盘时，迟到读档不得覆盖新状态。
                    if (!canApplyLoadedRecord(record, revision, status, mode, side,
                            AppContext.getInstance().getReplayController())) {
                        AppDialogs.message(ComponentFactory.getGobang(), "导入棋局", "当前对局已改变，请重新导入", AppDialogs.Kind.WARNING);
                        return;
                    }
                    controller().applyLoadedRecord(loaded);
                    Toast.show(ComponentFactory.getGobang(), "棋局导入完毕");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (RuntimeException e) {
                    reportActionFailure(e);
                    updateControlPanel();
                } catch (java.util.concurrent.ExecutionException e) {
                    log.error("棋局导入失败", e.getCause());
                    AppDialogs.message(ComponentFactory.getGobang(), "导入棋局", "棋局导入失败", AppDialogs.Kind.ERROR);
                }
            }
        }.execute();
    }

    static boolean canApplyLoadedRecord(ChessRecord record, long revision, int status, int mode,
                                        int side, ReplayController replay) {
        return record.getRevision() == revision && record.getStatus() == status
                && record.getMode() == mode && record.getPlayerSide() == side
                && (replay == null || !replay.isActive());
    }

}
