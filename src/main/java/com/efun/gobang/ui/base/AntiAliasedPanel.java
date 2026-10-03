package com.efun.gobang.ui.base;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JPanel;

/**
 * 抗锯齿面板
 */
public class AntiAliasedPanel extends JPanel {
	public void paintChildren(Graphics g){
		Graphics2D g2 = (Graphics2D)g;
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
							RenderingHints.VALUE_ANTIALIAS_ON);
		super.paintChildren(g2);
	}
}
