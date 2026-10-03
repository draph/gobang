package com.efun.gobang.util;

import com.efun.gobang.ui.factory.ComponentFactory;

public class GlobalAction {
	/**
	 * 关闭背景选择窗口
	 */
	public static void closeBackgroundSelWindow(){
		if(ComponentFactory.getStyleChangeWindow().isVisible())
			ComponentFactory.getStyleChangeWindow().close();
	}

	/**
	 * 关闭所有弹出窗口
	 */
	public static void closeAllWindows(){
		closeBackgroundSelWindow();
		ComponentFactory.getMusicSelectWindow().close();
		ComponentFactory.getDifficultySelectWindow().close();
		ComponentFactory.getModeSelectWindow().close();
	}
}
