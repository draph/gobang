package com.efun.gobang.ui.popwin.style;

import java.awt.Color;

import javax.swing.JWindow;

/**
 * 模式选择弹窗：点击标题栏 AI/1v1 标签后弹出，选择后才切换模式。
 */
public class ModeSelectWindow extends JWindow {
    public ModeSelectWindow() {
        setBackground(new Color(0, 0, 0, 0));
        recreatePanel();
    }

    @Override
    public void setVisible(boolean visible) {
        if (visible) {
            recreatePanel();
        }
        super.setVisible(visible);
    }

    public void close() {
        setVisible(false);
    }

    private void recreatePanel() {
        setContentPane(new ModeSelectPanel());
        pack();
    }
}
