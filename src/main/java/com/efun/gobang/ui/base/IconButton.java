package com.efun.gobang.ui.base;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JButton;

import com.efun.gobang.ui.base.VectorIcon.Glyph;

/**
 * 矢量图标按钮：悬停/按下时显示圆角浅色底并改变图标颜色，
 * 用状态代替多张图片切换，背景透明，可叠在任意壁纸上。
 */
@SuppressWarnings("serial")
public class IconButton extends JButton {

    private static final Color DANGER_HOVER_BG = new Color(0xE8, 0x11, 0x23);
    private static final Color DANGER_PRESSED_BG = new Color(0xB3, 0x0D, 0x1B);

    private final VectorIcon icon;
    private final Color normalColor = UiColors.NORMAL;
    private boolean danger;
    private boolean selected;
    private boolean active;

    public IconButton(Glyph glyph, int width, int height, int iconSize) {
        icon = new VectorIcon(glyph, normalColor, iconSize);
        setIcon(icon);
        setText(null);
        setMargin(new Insets(0, 0, 0, 0));
        setIconTextGap(0);
        setBorder(null);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setFocusable(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        Dimension size = new Dimension(width, height);
        setSize(size);
        setPreferredSize(size);
        setMaximumSize(size);
        setMinimumSize(size);
    }

    /** 切换图标图形（如音乐/音效的开关） */
    public void setGlyph(Glyph glyph) {
        icon.setGlyph(glyph);
        repaint();
    }

    /** 选中态使用高亮色表示“开启” */
    public void setSelected(boolean selected) {
        if (this.selected != selected) {
            this.selected = selected;
            repaint();
        }
    }

    public boolean isSelected() {
        return selected;
    }

    /** 持续高亮态（如弹窗打开）：保持蓝色淡底与高亮图标，直到再次调用传入 false */
    public void setActive(boolean active) {
        if (this.active != active) {
            this.active = active;
            repaint();
        }
    }

    public boolean isActive() {
        return active;
    }

    /** 危险操作（关闭）使用红色悬停底与白色图标 */
    public void setDanger(boolean danger) {
        this.danger = danger;
    }

    @Override
    protected void paintComponent(Graphics g) {
        boolean pressed = getModel().isPressed() && getModel().isArmed();
        boolean hover = getModel().isRollover();

        if (active || hover || pressed) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(backgroundColor(pressed, hover));
            g2.fill(new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 8, 8));
            g2.dispose();
        }

        icon.setColor(foregroundColor(pressed, hover));
        super.paintComponent(g);
    }

    private Color backgroundColor(boolean pressed, boolean hover) {
        if (danger) {
            return pressed ? DANGER_PRESSED_BG : DANGER_HOVER_BG;
        }
        if (active) {
            if (pressed) {
                return UiColors.BG_ACTIVE_PRESSED;
            }
            return hover ? UiColors.BG_ACTIVE_HOVER : UiColors.BG_ACTIVE;
        }
        return pressed ? UiColors.BG_PRESSED : UiColors.BG_HOVER;
    }

    private Color foregroundColor(boolean pressed, boolean hover) {
        if (danger && (pressed || hover)) {
            return Color.WHITE;
        }
        if (pressed) {
            return UiColors.PRESSED;
        }
        if (active || selected || hover) {
            return UiColors.HOVER;
        }
        return normalColor;
    }
}
