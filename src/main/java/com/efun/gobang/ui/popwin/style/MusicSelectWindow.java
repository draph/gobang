package com.efun.gobang.ui.popwin.style;

import java.awt.Color;

import javax.swing.JWindow;

/**
 * @description: 音乐选择弹窗
 * @author: efun
 * @create: 2026/05/16
 */
public class MusicSelectWindow extends JWindow{
	
	public MusicSelectWindow(){
		setBackground(new Color(0, 0, 0, 0));
		recreatePanel();
	}
	
	@Override
	public void setVisible(boolean visible){
		if (visible) {
			recreatePanel();
		}
		super.setVisible(visible);
	}
	
	public void close(){
		setVisible(false);
	}
	
	public void recreatePanel(){
		// 每次打开时重建面板，按当前 musicId 显示选中曲目。
		setContentPane(new MusicSelectPanel());
		pack();
	}
}
