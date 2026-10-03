package com.efun.gobang.ui.popwin.style;

import com.efun.gobang.constant.GameConst;
import com.efun.gobang.record.ChessRecord;
import com.efun.gobang.ui.factory.ComponentFactory;
import java.awt.Color;
import javax.swing.JLabel;

/**
 * 模式选择面板：人机对战 / 双人对战，选中后由 TitlePanel 执行切换。
 */
public class ModeSelectPanel extends DropdownSelectPanel {
    private final int[] modes = { GameConst.MODE_AI, GameConst.MODE_PERSONAL };
    private final String[] names = { "人机对战", "双人对战" };

    public ModeSelectPanel() {
        super(2);
        init();
    }

    private void init() {
        int currentMode = ChessRecord.getInstance().getMode();

        for (int i = 0; i < modes.length; i++) {
            final int modeId = modes[i];
            final boolean isCurrent = modeId == currentMode;
            final JLabel lbl = new JLabel(names[i]);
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
                    ComponentFactory.getModeSelectWindow().close();
                    if (!isCurrent) {
                        ComponentFactory.getTitlePanel().selectMode(modeId);
                    }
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
