package com.efun.gobang.ui.base;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;
import javax.swing.JLabel;

/**
 * 文字按钮：悬停、按下和弹窗展开时显示背景，并与 IconButton 共用状态颜色。
 */
@SuppressWarnings("serial")
public class TextButton extends JLabel {

    protected static final int PADDING_X = 6;
    protected static final int HEIGHT = 20;

    private Color normalColor;
    private boolean hover;
    private boolean pressed;
    private boolean active;
    private Runnable onClick;

    public TextButton() {
        this(null);
    }

    public TextButton(String text) {
        super(text, JLabel.CENTER);
        normalColor = getForeground();
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                applyStateColor();
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                if (!pressed) {
                    applyStateColor();
                }
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) {
                    pressed = true;
                    applyStateColor();
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!pressed) {
                    return;
                }
                pressed = false;
                applyStateColor();
                repaint();
                if (contains(e.getPoint()) && onClick != null) {
                    onClick.run();
                }
            }
        });
    }

    /** 常态文字颜色（默认取构造时的前景色） */
    public void setNormalColor(Color color) {
        this.normalColor = color;
        if (!hover && !pressed && !active) {
            applyStateColor();
        }
    }

    /** 弹窗展开时持续高亮，直到再次传入 false */
    public void setActive(boolean active) {
        if (this.active != active) {
            this.active = active;
            applyStateColor();
            repaint();
        }
    }

    /** 点击（鼠标在按钮内释放）时触发 */
    public void setOnClick(Runnable onClick) {
        this.onClick = onClick;
    }

    @Override
    public void setIcon(Icon icon) {
        super.setIcon(icon);
        tintIcon(currentStateColor());
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        return new Dimension(size.width + PADDING_X * 2, HEIGHT);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (active || hover || pressed) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(backgroundColor());
            g2.fill(new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 8, 8));
            g2.dispose();
        }
        super.paintComponent(g);
    }

    private Color backgroundColor() {
        if (active) {
            if (pressed) {
                return UiColors.BG_ACTIVE_PRESSED;
            }
            return hover ? UiColors.BG_ACTIVE_HOVER : UiColors.BG_ACTIVE;
        }
        return pressed ? UiColors.BG_PRESSED : UiColors.BG_HOVER;
    }

    private Color currentStateColor() {
        if (pressed) {
            return UiColors.PRESSED;
        }
        if (active || hover) {
            return UiColors.HOVER;
        }
        return normalColor;
    }

    private void applyStateColor() {
        Color color = currentStateColor();
        setForeground(color);
        tintIcon(color);
    }

    private void tintIcon(Color color) {
        Icon icon = getIcon();
        if (icon instanceof TintableIcon) {
            ((TintableIcon) icon).setColor(color);
        }
    }
}
