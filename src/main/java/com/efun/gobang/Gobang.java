package com.efun.gobang;

import javax.swing.SwingUtilities;

import com.efun.gobang.ui.Splash;

/**
 * 程序入口
 * @author efun
 *
 */
public class Gobang {
	public static void main(String[] args) {
		// 程序退出时停止背景音乐
		Runtime.getRuntime().addShutdownHook(new Thread(() -> {
			com.efun.gobang.media.MusicThread.getInstance().stopMusic();
		}));

		SwingUtilities.invokeLater(new Runnable() {
			public void run() {
				new Splash();
			}
		});
	}
}
