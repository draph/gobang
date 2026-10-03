package com.efun.gobang.ui.base;

import java.awt.Dimension;

import javax.swing.Icon;

/**
 * 歌名标签：宽度随图标与文字自适应，状态反馈继承 TextButton。
 */
@SuppressWarnings("serial")
public class MusicNameLabel extends TextButton {

    private static final int MIN_WIDTH = 40;
    private static final int MAX_WIDTH = 120;

    public MusicNameLabel() {
        super();
    }

    @Override
    public Dimension getPreferredSize() {
        return computeSize();
    }

    @Override
    public Dimension getMaximumSize() {
        return computeSize();
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(MIN_WIDTH, HEIGHT);
    }

    @Override
    public void setText(String text) {
        super.setText(text);
        revalidate();
    }

    @Override
    public void setIcon(Icon icon) {
        super.setIcon(icon);
        revalidate();
    }

    /** 宽度 = 图标宽 + 图标文字间距 + 文字宽 + 左右内边距，超出时由 JLabel 自动省略 */
    private Dimension computeSize() {
        int width = PADDING_X * 2;
        Icon icon = getIcon();
        if (icon != null) {
            width += icon.getIconWidth() + getIconTextGap();
        }
        String text = getText();
        if (text != null && !text.isEmpty()) {
            width += getFontMetrics(getFont()).stringWidth(text);
        }
        width = Math.max(MIN_WIDTH, Math.min(MAX_WIDTH, width));
        return new Dimension(width, HEIGHT);
    }
}
