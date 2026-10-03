package com.efun.gobang.ui.base;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JButton;

/**
 * 侧边面板操作按钮：矢量图标 + 文字、圆角背景。
 * 默认态统一为浅灰底，悬停/按下时用颜色提示操作性质：
 * 主操作变蓝色实底白字，危险操作变红色实底白字，次操作显示浅蓝底蓝字；
 * 禁用态统一为无底灰字。状态反馈与标题栏 IconButton 共用 UiColors。
 */
@SuppressWarnings("serial")
public class MenuButton extends JButton {

    /** 按钮样式 */
    public enum Variant {
        /** 主操作：蓝色实底白字 */
        PRIMARY,
        /** 次操作：浅灰底深灰字 */
        SECONDARY,
        /** 危险操作：悬停红色实底白字 */
        DANGER
    }

    private static final int RADIUS = 10;
    private static final int ICON_SIZE = 16;
    private static final int ICON_GAP = 6;
    private static final Color RESTING_BG = new Color(0, 0, 0, 14);
    private static final Color DANGER_HOVER_BG = new Color(0xE8, 0x11, 0x23);
    private static final Color DANGER_PRESSED_BG = new Color(0xB3, 0x0D, 0x1B);
    private static final Color DISABLED_TEXT = new Color(0xB0, 0xB0, 0xB0);

    private final VectorIcon icon;
    private final Variant variant;
    private final int iconSize;
    private final int iconGap;

    public MenuButton(String text, VectorIcon.Glyph glyph, int width, int height, Variant variant) {
        this(text, glyph, width, height, variant, ICON_SIZE, ICON_GAP, 13f);
    }

    /** 紧凑规格：图标更小、字号更小，用于并排的次要按钮 */
    public MenuButton(String text, VectorIcon.Glyph glyph, int width, int height, Variant variant,
                      int iconSize, int iconGap, float fontSize) {
        super(text);
        this.variant = variant;
        this.iconSize = iconSize;
        this.iconGap = iconGap;
        this.icon = new VectorIcon(glyph, UiColors.NORMAL, iconSize);
        setFont(getFont().deriveFont(java.awt.Font.BOLD, fontSize));
        setBorder(null);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setFocusable(false);
        setOpaque(false);
        setMargin(new Insets(0, 0, 0, 0));
        setIconTextGap(0);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        Dimension size = new Dimension(width, height);
        setSize(size);
        setPreferredSize(size);
        setMaximumSize(size);
        setMinimumSize(size);

        getModel().addChangeListener(e -> repaint());
    }

    /** 切换图标图形（如暂停/继续共用同一按钮） */
    public void setGlyph(VectorIcon.Glyph glyph) {
        icon.setGlyph(glyph);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        boolean enabled = isEnabled();
        boolean pressed = getModel().isPressed() && getModel().isArmed();
        boolean hover = enabled && getModel().isRollover();

        Color background = backgroundColor(enabled, pressed, hover);
        if (background != null) {
            g2.setColor(background);
            g2.fill(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, RADIUS, RADIUS));
        }

        Color foreground = foregroundColor(enabled, pressed, hover);
        icon.setColor(foreground);

        String text = getText();
        FontMetrics fm = g2.getFontMetrics(getFont());
        int contentWidth = iconSize + iconGap + fm.stringWidth(text);
        int x = (getWidth() - contentWidth) / 2;
        icon.paintIcon(this, g2, x, (getHeight() - iconSize) / 2);

        g2.setFont(getFont());
        g2.setColor(foreground);
        g2.drawString(text, x + iconSize + iconGap, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
    }

    private Color backgroundColor(boolean enabled, boolean pressed, boolean hover) {
        if (!enabled) {
            return null;
        }
        if (!hover) {
            return pressed ? pressedBackground() : RESTING_BG;
        }
        switch (variant) {
            case PRIMARY:
                return UiColors.HOVER;
            case DANGER:
                return DANGER_HOVER_BG;
            default:
                return UiColors.BG_ACTIVE;
        }
    }

    private Color pressedBackground() {
        switch (variant) {
            case PRIMARY:
                return UiColors.PRESSED;
            case DANGER:
                return DANGER_PRESSED_BG;
            default:
                return UiColors.BG_ACTIVE_PRESSED;
        }
    }

    private Color foregroundColor(boolean enabled, boolean pressed, boolean hover) {
        if (!enabled) {
            return DISABLED_TEXT;
        }
        if ((variant == Variant.PRIMARY || variant == Variant.DANGER) && (pressed || hover)) {
            return Color.WHITE;
        }
        if (pressed) {
            return UiColors.PRESSED;
        }
        if (hover) {
            return UiColors.HOVER;
        }
        return UiColors.NORMAL;
    }
}
