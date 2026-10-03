package com.efun.gobang.ui.popwin.style;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

/** 标题栏下拉菜单共用的边框和尺寸设置。 */
abstract class DropdownSelectPanel extends JPanel {
    static final int WIDTH = 144;
    static final int ROW_HEIGHT = 30;
    private static final int INSET = 5;
    private static final Color SURFACE = new Color(255, 255, 255, 248);
    private static final Color OUTLINE = new Color(40, 65, 82, 55);

    DropdownSelectPanel(int itemCount) {
        this(itemCount, WIDTH);
    }

    DropdownSelectPanel(int itemCount, int width) {
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(INSET, INSET, INSET, INSET));
        setPreferredSize(new Dimension(width, Math.max(40, itemCount * ROW_HEIGHT + INSET * 2)));
        setLayout(new javax.swing.BoxLayout(this, javax.swing.BoxLayout.Y_AXIS));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(SURFACE);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        g2.setColor(OUTLINE);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        g2.dispose();
    }
}
