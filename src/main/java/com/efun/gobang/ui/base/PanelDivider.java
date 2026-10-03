package com.efun.gobang.ui.base;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;

import javax.swing.JPanel;

/**
 * 侧边面板双线浮雕分割线：上暗下亮，浅色背景显阴影线、深色背景显高光线。
 * 供右侧操作面板和复盘面板共用。
 */
@SuppressWarnings("serial")
public class PanelDivider extends JPanel {
    private static final Color DIVIDER_SHADOW = new Color(0, 0, 0, 35);
    private static final Color DIVIDER_HIGHLIGHT = new Color(255, 255, 255, 110);

    public PanelDivider() {
        this(96);
    }

    public PanelDivider(int width) {
        setOpaque(false);
        Dimension size = new Dimension(width, 2);
        setPreferredSize(size);
        setMaximumSize(size);
        setMinimumSize(size);
        setAlignmentX(CENTER_ALIGNMENT);
    }

    @Override
    protected void paintComponent(Graphics g) {
        g.setColor(DIVIDER_SHADOW);
        g.fillRect(0, 0, getWidth(), 1);
        g.setColor(DIVIDER_HIGHLIGHT);
        g.fillRect(0, 1, getWidth(), 1);
    }
}
