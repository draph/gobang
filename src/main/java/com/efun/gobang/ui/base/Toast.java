package com.efun.gobang.ui.base;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

public class Toast {

    public static void show(JFrame parent, String message) {
        show(parent, message, 2500);
    }

    public static void show(JFrame parent, String message, int duration) {
        JWindow window = new JWindow(parent);
        window.setFocusableWindowState(false);
        window.setAlwaysOnTop(true);

        JLabel label = new JLabel(message, SwingConstants.CENTER);
        label.setFont(new Font("微软雅黑", Font.PLAIN, 16));
        label.setForeground(Color.WHITE);
        label.setBorder(new EmptyBorder(12, 28, 12, 28));

        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0, 0, 0, 190));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        panel.add(label);

        window.setContentPane(panel);
        window.pack();

        int x = parent.getX() + (parent.getWidth() - window.getWidth()) / 2;
        int y = parent.getY() + 60;
        window.setLocation(x, y);

        window.setVisible(true);

        Timer timer = new Timer(duration, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                window.dispose();
            }
        });
        timer.setRepeats(false);
        timer.start();
    }
}
