package com.efun.gobang.ui.popwin.style;

import java.awt.Color;
import java.awt.Container;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

import javax.swing.JWindow;

/**
 * @description: 样式设置弹窗
 * @author: efun
 * @create: 2019/8/12 19:37
 */
public class StyleChangeWindow extends JWindow{
	public StyleChangeWindow(){
		createStyleWindow();
	}
	
	private void createStyleWindow(){
		Container c = getContentPane();
		c.setBackground(Color.WHITE);
		this.setOpacity(1f);
		
		c.setLayout(new BorderLayout());
		JPanel backgrounds = new BackgroundSelectPanel();
		backgrounds.setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));
		c.add(backgrounds, BorderLayout.CENTER);
		pack();
	}
	
	public void close(){
		setVisible(false);
	}
}



