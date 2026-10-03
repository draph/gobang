package com.efun.gobang.ui.base;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;

/** 棋谱行：棋子、手数和坐标各自对齐。 */
public class CellRenderer extends JPanel implements ListCellRenderer<Object[]> {
    private static final Color LATEST = new Color(227, 236, 229, 195);
    private final JLabel stone = new JLabel();
    private final JLabel number = new JLabel();
    private final JLabel coordinate = new JLabel();
    private boolean highlighted;

    public CellRenderer() {
        super(new BorderLayout(7, 0));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(0, 13, 0, 12));
        stone.setPreferredSize(new java.awt.Dimension(19, 28));
        number.setPreferredSize(new java.awt.Dimension(27, 28));
        number.setFont(number.getFont().deriveFont(Font.PLAIN, 12f));
        number.setForeground(new Color(0x69716B));
        coordinate.setFont(coordinate.getFont().deriveFont(Font.BOLD, 13f));
        coordinate.setForeground(UiColors.NORMAL);
        add(stone, BorderLayout.WEST);
        add(number, BorderLayout.CENTER);
        add(coordinate, BorderLayout.EAST);
    }

    @Override
    public Component getListCellRendererComponent(JList<? extends Object[]> list, Object[] value,
            int index, boolean isSelected, boolean cellHasFocus) {
        stone.setIcon((Icon) value[0]);
        number.setText(String.valueOf(value[1]));
        coordinate.setText(String.valueOf(value[2]));
        highlighted = isSelected || index == list.getModel().getSize() - 1;
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (highlighted) {
            g.setColor(LATEST);
            g.fillRect(0, 0, getWidth(), getHeight());
        }
        super.paintComponent(g);
    }
}
