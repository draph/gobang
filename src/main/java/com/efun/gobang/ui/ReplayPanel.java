package com.efun.gobang.ui;

import com.efun.gobang.ui.dialog.AppDialogs;
import com.efun.gobang.app.AppContext;
import com.efun.gobang.constant.GameConst;
import com.efun.gobang.control.ReplayController;
import com.efun.gobang.record.ChessProperties;
import com.efun.gobang.ui.base.MenuButton;
import com.efun.gobang.ui.base.MenuButton.Variant;
import com.efun.gobang.ui.base.PanelDivider;
import com.efun.gobang.ui.base.VectorIcon;
import com.efun.gobang.ui.constant.ViewConst;
import com.efun.gobang.ui.factory.ComponentFactory;
import com.efun.gobang.util.ChessUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.RoundRectangle2D;

/**
 * 复盘面板：终局后替换右侧操作面板，提供上一步/下一步、自动打谱与退出复盘。
 * 布局与配色沿用 ControlPanel：透明背景、华文行楷标题、宋体小标题、浮雕分割线与矢量按钮。
 */
@SuppressWarnings("serial")
public class ReplayPanel extends JPanel implements ReplayController.Listener {
    private static final Color CAPTION_COLOR = new Color(0x80, 0x80, 0x80);
    private static final Color TITLE_COLOR = new Color(0x33, 0x33, 0x33);
    private static final Color STEP_TEXT_COLOR = new Color(0x55, 0x55, 0x55);
    private static final Color STEP_CARD_BG = new Color(0, 0, 0, 14);
    private static final int BUTTON_WIDTH = 108;
    private static final int BUTTON_HEIGHT = 34;

    private final JLabel stepLab = new JLabel("\u7b2c 0 / 0 \u624b");             //第 0 / 0 手
    private final JLabel moveLab = new JLabel("\u5c1a\u672a\u843d\u5b50");        //尚未落子
    private MenuButton prevBtn;                                                   //上一步
    private MenuButton nextBtn;                                                   //下一步
    private MenuButton autoBtn;                                                   //自动打谱/停止打谱
    private MenuButton exitBtn;                                                   //退出复盘

    public ReplayPanel() {
        createPanel();
        addAction();
        bindController();
        refresh();
    }

    private void createPanel() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(26, 16, 16, 16));

        JLabel captionLab = new JLabel("\u68cb\u5c40\u590d\u76d8");              //棋局复盘
        captionLab.setFont(new Font("宋体", Font.PLAIN, 12));
        captionLab.setForeground(CAPTION_COLOR);
        captionLab.setAlignmentX(CENTER_ALIGNMENT);

        JLabel titleLab = new JLabel("\u590d\u76d8");                            //复盘
        titleLab.setFont(new Font("华文行楷", Font.PLAIN, 24));
        titleLab.setForeground(TITLE_COLOR);
        titleLab.setAlignmentX(CENTER_ALIGNMENT);

        prevBtn = createButton("\u4e0a\u4e00\u6b65", VectorIcon.Glyph.UNDO, Variant.SECONDARY, "回退一手");       //上一步
        nextBtn = createButton("\u4e0b\u4e00\u6b65", VectorIcon.Glyph.NEXT, Variant.SECONDARY, "前进一手");       //下一步
        autoBtn = createButton("\u81ea\u52a8\u6253\u8c31", VectorIcon.Glyph.PLAY, Variant.PRIMARY, "每 2 秒自动落一手"); //自动打谱
        exitBtn = createButton("\u9000\u51fa\u590d\u76d8", VectorIcon.Glyph.CLOSE, Variant.SECONDARY, "退出复盘");  //退出复盘

        add(Box.createVerticalStrut(8));
        add(captionLab);
        add(Box.createVerticalStrut(2));
        add(titleLab);
        add(Box.createVerticalStrut(12));
        add(new PanelDivider());
        add(Box.createVerticalStrut(16));
        add(createStepCard());
        add(Box.createVerticalStrut(18));
        add(prevBtn);
        add(Box.createVerticalStrut(10));
        add(nextBtn);
        add(Box.createVerticalStrut(10));
        add(autoBtn);
        add(Box.createVerticalGlue());
        add(new PanelDivider());
        add(Box.createVerticalStrut(10));
        add(exitBtn);
        add(Box.createVerticalStrut(6));

        Dimension size = new Dimension(145, ViewConst.GOBANG_HEIGHT);
        setSize(size);
        setPreferredSize(size);
        setMaximumSize(size);
        setMinimumSize(size);
        setOpaque(false);
    }

    /**
     * 计步卡：圆角浅灰底，上行显示手数，下行显示当前手颜色与坐标
     */
    private JPanel createStepCard() {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(STEP_CARD_BG);
                g2.fill(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, 10, 10));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setAlignmentX(CENTER_ALIGNMENT);
        Dimension size = new Dimension(BUTTON_WIDTH, 54);
        card.setSize(size);
        card.setPreferredSize(size);
        card.setMaximumSize(size);
        card.setMinimumSize(size);

        stepLab.setFont(new Font("宋体", Font.BOLD, 13));
        stepLab.setForeground(STEP_TEXT_COLOR);
        stepLab.setAlignmentX(CENTER_ALIGNMENT);

        moveLab.setFont(new Font("宋体", Font.PLAIN, 12));
        moveLab.setForeground(CAPTION_COLOR);
        moveLab.setAlignmentX(CENTER_ALIGNMENT);

        card.add(Box.createVerticalStrut(9));
        card.add(stepLab);
        card.add(Box.createVerticalStrut(4));
        card.add(moveLab);
        return card;
    }

    private MenuButton createButton(String text, VectorIcon.Glyph glyph, Variant variant, String tip) {
        MenuButton button = new MenuButton(text, glyph, BUTTON_WIDTH, BUTTON_HEIGHT, variant);
        button.setToolTipText(tip);
        button.setAlignmentX(CENTER_ALIGNMENT);
        return button;
    }

    private void addAction() {
        prevBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent arg0) {
                ReplayController controller = getController();
                if (controller != null) {
                    controller.prev();
                }
            }
        });

        nextBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent arg0) {
                ReplayController controller = getController();
                if (controller != null) {
                    controller.next();
                }
            }
        });

        autoBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent arg0) {
                ReplayController controller = getController();
                if (controller != null) {
                    controller.toggleAuto();
                }
            }
        });

        exitBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent arg0) {
                boolean confirm = AppDialogs.confirm(ComponentFactory.getGobang(), "退出复盘", "退出复盘将回到终局棋面，确定要退出吗？", AppDialogs.Action.EXIT_REPLAY, "退出复盘", "取消");
                if (!confirm) {
                    return;
                }
                ReplayController controller = getController();
                if (controller != null) {
                    controller.exitReplay();
                }
                ComponentFactory.getGobangPanel().showControlPanel();
                ComponentFactory.getControlPanel().updateControlPanel();
            }
        });
    }

    private void bindController() {
        ReplayController controller = getController();
        if (controller != null) {
            controller.setListener(this);
        }
    }

    private ReplayController getController() {
        try {
            return AppContext.getInstance().getReplayController();
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public void onReplayStateChanged() {
        SwingUtilities.invokeLater(this::refresh);
    }

    /**
     * 刷新计步、当前手与按钮状态
     */
    public void refresh() {
        ReplayController controller = getController();
        if (controller == null) {
            return;
        }
        controller.setListener(this);
        int step = controller.getStep();
        int total = controller.getTotal();
        stepLab.setText("\u7b2c " + step + " / " + total + " \u624b");            //第 n / m 手

        ChessProperties move = controller.getCurrentMove();
        if (move == null) {
            moveLab.setText("\u5c1a\u672a\u843d\u5b50");                          //尚未落子
        } else {
            String color = move.getType() == GameConst.CHESS_WHITE ? "\u767d" : "\u9ed1";  //白/黑
            moveLab.setText(color + "  " + ChessUtil.coordinateConvert(move.getX(), move.getY()));
        }

        prevBtn.setEnabled(controller.canPrev());
        nextBtn.setEnabled(controller.canNext());
        autoBtn.setEnabled(controller.isActive());
        if (controller.isAutoPlaying()) {
            autoBtn.setText("\u505c\u6b62\u6253\u8c31");                          //停止打谱
            autoBtn.setGlyph(VectorIcon.Glyph.STOP);
            autoBtn.setToolTipText("停止自动打谱");
        } else {
            autoBtn.setText("\u81ea\u52a8\u6253\u8c31");                          //自动打谱
            autoBtn.setGlyph(VectorIcon.Glyph.PLAY);
            autoBtn.setToolTipText("每 2 秒自动落一手");
        }
    }
}
