package com.efun.gobang.ui.base;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JComponent;

public class SimpleCheckBox extends JComponent {
    private boolean selected = false;
    private String text = "";
    private boolean hovered;
    
    public SimpleCheckBox() {
        setPreferredSize(new Dimension(20, 20));
        setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!contains(e.getPoint())) return;
                selected = !selected;
                repaint();
                firePropertyChange("selected", !selected, selected);
            }
        });
    }
    
    public SimpleCheckBox(String text) {
        this();
        this.text = text;
        Dimension size = new Dimension(154, 36);
        setPreferredSize(size);
        setMaximumSize(size);
        setAlignmentX(LEFT_ALIGNMENT);
    }
    
    public boolean isSelected() {
        return selected;
    }
    
    public void setSelected(boolean selected) {
        boolean old = this.selected;
        this.selected = selected;
        if (old != selected) {
            repaint();
            firePropertyChange("selected", old, selected);
        }
    }
    
    public void setText(String text) {
        this.text = text;
        repaint();
    }
    
    public String getText() {
        return text;
    }
    
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (hovered) {
            g2d.setColor(new Color(231, 235, 231, 185));
            g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
        }
        
        int boxSize = 17;
        int boxX = 8;
        int boxY = (getHeight() - boxSize) / 2;
        
        g2d.setColor(selected ? UiColors.HOVER : Color.WHITE);
        g2d.fillRoundRect(boxX, boxY, boxSize, boxSize, 5, 5);
        
        g2d.setColor(selected ? UiColors.HOVER : new Color(0xA8B1AB));
        g2d.drawRoundRect(boxX, boxY, boxSize, boxSize, 5, 5);
        
        if (selected) {
            g2d.setColor(Color.WHITE);
            g2d.setStroke(new java.awt.BasicStroke(2));
            int[] xPoints = {boxX + 4, boxX + 8, boxX + 13};
            int[] yPoints = {boxY + 9, boxY + 12, boxY + 5};
            g2d.drawPolyline(xPoints, yPoints, 3);
        }
        
        if (text != null && !text.isEmpty()) {
            g2d.setColor(UiColors.NORMAL);
            g2d.setFont(getFont().deriveFont(java.awt.Font.PLAIN, 13f));
            int textX = boxX + boxSize + 11;
            int textY = (getHeight() + g2d.getFontMetrics().getAscent() - g2d.getFontMetrics().getDescent()) / 2;
            g2d.drawString(text, textX, textY);
        }
        g2d.dispose();
    }
}
