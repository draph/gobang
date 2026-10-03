package com.efun.gobang.ui.popwin.style;

import java.awt.Color;
import javax.swing.JWindow;

public class DifficultySelectWindow extends JWindow {
    public DifficultySelectWindow() {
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
        setContentPane(new DifficultySelectPanel());
        pack();
    }
}
