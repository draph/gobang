package com.efun.gobang.ui.popwin.style;

import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.ui.base.SimpleCheckBox;
import com.efun.gobang.ui.base.UiColors;
import com.efun.gobang.ui.factory.ComponentFactory;
import java.awt.BorderLayout;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class SettingPanel extends JPanel {
    public SettingPanel() {
        super(new BorderLayout());
        setOpaque(false);

        JLabel title = new JLabel("设置");
        title.setHorizontalAlignment(JLabel.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        title.setForeground(UiColors.NORMAL);
        title.setBorder(BorderFactory.createEmptyBorder(17, 0, 13, 0));
        add(title, BorderLayout.NORTH);

        JPanel options = new JPanel();
        options.setOpaque(false);
        options.setLayout(new BoxLayout(options, BoxLayout.Y_AXIS));
        options.setBorder(BorderFactory.createEmptyBorder(4, 10, 0, 10));
        options.add(option("棋盘坐标", GlobalParams.mark, () -> {
            GlobalParams.mark = !GlobalParams.mark;
            ComponentFactory.getChessBoardFull().showOrHideMark();
        }));
        options.add(Box.createVerticalStrut(7));
        options.add(option("棋子步数", GlobalParams.numMark, () -> {
            GlobalParams.numMark = !GlobalParams.numMark;
            ComponentFactory.getChessBoard().repaint();
        }));
        options.add(Box.createVerticalStrut(7));
        options.add(option("禁手规则", GlobalParams.ban, () -> GlobalParams.ban = !GlobalParams.ban));
        options.add(Box.createVerticalStrut(7));
        options.add(option("棋谱记录", GlobalParams.record, () -> {
            GlobalParams.record = !GlobalParams.record;
            if (GlobalParams.record) ComponentFactory.getChessRecordWindow().open();
            else ComponentFactory.getChessRecordWindow().close();
        }));
        add(options, BorderLayout.CENTER);
        add(new AboutPanel(), BorderLayout.SOUTH);
    }

    private SimpleCheckBox option(String text, boolean selected, Runnable action) {
        SimpleCheckBox checkbox = new SimpleCheckBox(text);
        checkbox.setSelected(selected);
        checkbox.addPropertyChangeListener("selected", e -> action.run());
        return checkbox;
    }
}
