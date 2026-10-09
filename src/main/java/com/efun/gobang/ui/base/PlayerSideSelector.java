package com.efun.gobang.ui.base;

import com.efun.gobang.constant.GameConst;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import javax.swing.*;

/** 开局执棋选择；选择暂存在界面，开始新局时才提交到棋局。 */
@SuppressWarnings("serial")
public class PlayerSideSelector extends JPanel {
    private static final Color SELECTED_BACKGROUND = new Color(30, 111, 217, 30);
    private static final Color SELECTED_TEXT = new Color(0x416A88);
    private static final Color OUTLINE = new Color(74, 74, 74, 70);
    private final JToggleButton black = new SideButton(GameConst.CHESS_BLACK);
    private final JToggleButton white = new SideButton(GameConst.CHESS_WHITE);

    public PlayerSideSelector(int side) {
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setAlignmentX(CENTER_ALIGNMENT);
        JLabel caption = new JLabel("玩家执棋");
        caption.setFont(caption.getFont().deriveFont(12f));
        caption.setForeground(new Color(0x808080));
        caption.setAlignmentX(CENTER_ALIGNMENT);
        add(caption);
        add(Box.createVerticalStrut(5));
        JPanel row = new SegmentRow();
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(108, 46));
        row.setPreferredSize(new Dimension(108, 46));
        ButtonGroup group = new ButtonGroup();
        group.add(black);
        group.add(white);
        row.add(black);
        row.add(white);
        add(row);
        add(Box.createVerticalStrut(12));
        setMaximumSize(new Dimension(108, 78));
        setSide(side);
    }

    public int getSide() {
        return white.isSelected() ? GameConst.CHESS_WHITE : GameConst.CHESS_BLACK;
    }

    public void setSide(int side) {
        if (side != GameConst.CHESS_BLACK && side != GameConst.CHESS_WHITE) {
            throw new IllegalArgumentException("玩家执棋方必须是黑方或白方");
        }
        (side == GameConst.CHESS_BLACK ? black : white).setSelected(true);
    }

    public void updateAvailability(boolean aiMode, boolean playing, boolean replaying) {
        setVisible(aiMode);
        boolean enabled = aiMode && !playing && !replaying;
        String tip = replaying ? "复盘时不能修改执棋方"
                : playing ? "对局中不能修改执棋方，请结束对局后修改"
                : "选择将在新局开始时生效";
        for (JToggleButton button : new JToggleButton[]{black, white}) {
            button.setEnabled(enabled);
            button.setToolTipText(tip);
            button.setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        }
    }

    /** 同一外框裁切两侧背景，并在子组件绘制后覆盖细边框和分隔线。 */
    private static class SegmentRow extends JPanel {
        SegmentRow() {
            super(new GridLayout(1, 2));
        }

        @Override protected void paintChildren(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape outline = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, 8, 8);
            Graphics2D children = (Graphics2D) g.create();
            children.clip(outline);
            super.paintChildren(children);
            children.dispose();
            g.setColor(OUTLINE);
            g.draw(outline);
            int divider = getComponent(1).getX();
            g.drawLine(divider, 1, divider, getHeight() - 2);
            g.dispose();
        }
    }

    private static class SideButton extends JToggleButton {
        private final boolean blackSide;
        private boolean keyboardFocus;

        SideButton(int side) {
            blackSide = side == GameConst.CHESS_BLACK;
            setText(blackSide ? "黑 · 先手" : "白 · 后手");
            getAccessibleContext().setAccessibleName(getText());
            setFont(getFont().deriveFont(12f));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent event) {
                    keyboardFocus = switch (event.getCause()) {
                        case TRAVERSAL, TRAVERSAL_FORWARD, TRAVERSAL_BACKWARD,
                                TRAVERSAL_UP, TRAVERSAL_DOWN -> true;
                        default -> false;
                    };
                    repaint();
                }
                @Override public void focusLost(FocusEvent event) {
                    keyboardFocus = false;
                    repaint();
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent event) {
                    keyboardFocus = false;
                    repaint();
                }
            });
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (isSelected()) {
                g.setColor(SELECTED_BACKGROUND);
                g.fillRect(0, 0, getWidth(), getHeight());
            } else if (isEnabled() && getModel().isRollover()) {
                g.setColor(UiColors.BG_HOVER);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
            g.setColor(blackSide ? Color.BLACK : Color.WHITE);
            g.fillOval(12, 9, 10, 10);
            g.setColor(blackSide ? Color.BLACK : new Color(0x777777));
            g.drawOval(12, 9, 10, 10);
            g.setFont(getFont());
            g.setColor(isSelected() ? SELECTED_TEXT : isEnabled() ? UiColors.NORMAL : new Color(0x999999));
            g.drawString(blackSide ? "黑" : "白", 27, 19);
            String order = blackSide ? "先手" : "后手";
            g.drawString(order, (getWidth() - g.getFontMetrics().stringWidth(order)) / 2, 36);
            if (keyboardFocus && isEnabled()) {
                g.setColor(SELECTED_TEXT);
                g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND,
                        1f, new float[]{2f, 2f}, 0f));
                g.drawRoundRect(3, 3, getWidth() - 7, getHeight() - 7, 6, 6);
            }
            g.dispose();
        }
    }
}
