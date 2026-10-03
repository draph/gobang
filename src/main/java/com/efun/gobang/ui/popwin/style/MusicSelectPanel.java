package com.efun.gobang.ui.popwin.style;

import com.efun.gobang.media.MusicThread;
import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.ui.factory.ComponentFactory;
import java.awt.Color;
import javax.swing.JLabel;

/**
 * @description: 音乐选择面板
 * @author: efun
 * @create: 2026/05/16
 */
public class MusicSelectPanel extends DropdownSelectPanel {
	private static final int MUSIC_MENU_WIDTH = 196;

	public MusicSelectPanel() {
		super(GlobalParams.musicList.length, MUSIC_MENU_WIDTH);
		init();
	}

	private void init() {
		for (int i = 0; i < GlobalParams.musicList.length; i++) {
			JLabel lbl = new JLabel();
			String name = MusicThread.getMusicName(GlobalParams.musicList[i]);
			lbl.setText(name);
			boolean isCurrent = GlobalParams.musicId == i;
			lbl.setFont(new java.awt.Font("宋体", java.awt.Font.PLAIN, 13));
			lbl.setForeground(Color.BLACK);
			lbl.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
			lbl.setToolTipText("点击切换");
			lbl.setAlignmentX(LEFT_ALIGNMENT);
			lbl.setPreferredSize(new java.awt.Dimension(MUSIC_MENU_WIDTH - 10, ROW_HEIGHT));
			lbl.setMaximumSize(new java.awt.Dimension(MUSIC_MENU_WIDTH - 10, ROW_HEIGHT));
			lbl.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 10, 4, 6));
			if (isCurrent) {
				lbl.setBackground(new Color(66, 153, 207));
				lbl.setOpaque(true);
			}
			int idx = i;
			lbl.addMouseListener(new java.awt.event.MouseAdapter() {
				@Override
				public void mouseClicked(java.awt.event.MouseEvent e) {
					MusicThread.getInstance().switchMusic(idx);
					ComponentFactory.getMusicSelectWindow().close();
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
