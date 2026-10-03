package com.efun.gobang.ui.popwin.style;

import com.efun.gobang.ai.Difficulty;
import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.ui.factory.ComponentFactory;
import java.awt.Color;
import javax.swing.JLabel;

public class DifficultySelectPanel extends DropdownSelectPanel {
    public DifficultySelectPanel() {
        super(Difficulty.values().length);
        init();
    }

    private void init() {
        Difficulty[] levels = Difficulty.values();
        int currentId = GlobalParams.difficulty;

        for (Difficulty diff : levels) {
            JLabel lbl = new JLabel(diff.name);
            boolean isCurrent = diff.id == currentId;
            lbl.setFont(new java.awt.Font("宋体", java.awt.Font.PLAIN, 13));
            lbl.setForeground(Color.BLACK);
            lbl.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
            lbl.setToolTipText("点击切换");
            lbl.setAlignmentX(LEFT_ALIGNMENT);
            lbl.setPreferredSize(new java.awt.Dimension(WIDTH - 10, ROW_HEIGHT));
            lbl.setMaximumSize(new java.awt.Dimension(WIDTH - 10, ROW_HEIGHT));
            lbl.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 10, 4, 0));
            if (isCurrent) {
                lbl.setBackground(new Color(66, 153, 207));
                lbl.setOpaque(true);
            }
            lbl.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    GlobalParams.difficulty = diff.id;
                    ComponentFactory.getDifficultySelectWindow().close();
                    ComponentFactory.getTitlePanel().updateDifficultyBtn();
                }

                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    if (!isCurrent) {
                        lbl.setBackground(new Color(224, 239, 249));
                        lbl.setOpaque(true);
                    }
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    if (!isCurrent) {
                        lbl.setBackground(null);
                        lbl.setOpaque(false);
                    }
                }
            });
            add(lbl);
        }
    }
}
