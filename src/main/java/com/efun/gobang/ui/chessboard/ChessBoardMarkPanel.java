package com.efun.gobang.ui.chessboard;

import com.efun.gobang.ui.constant.ViewConst;
import com.efun.gobang.constant.GameConst;
import java.awt.Dimension;
import java.awt.Graphics;

import javax.swing.JPanel;


/**
 * @description: 棋盘坐标
 * @author: efun
 * @create: 2019/8/12 19:00
 */
@SuppressWarnings("serial")
public class ChessBoardMarkPanel extends JPanel {
	int type;
	Dimension size;
	boolean showMark;
	public ChessBoardMarkPanel(int type) {
		this.type = type;
		if (type == GameConst.CHESSBOARD_MARK_NORTH
				|| type == GameConst.CHESSBOARD_MARK_SOUTH)
			size = new Dimension(GameConst.CHESSBOARD_SIZE,GameConst.CHESSBOARD_MARK_SIZE);
		else if(type == GameConst.CHESSBOARD_MARK_WEST
				|| type == GameConst.CHESSBOARD_MARK_EAST)
			size = new Dimension(GameConst.CHESSBOARD_MARK_SIZE,GameConst.CHESSBOARD_SIZE);
		create();
	}

	private void create() {
		setSize(size);
		setPreferredSize(size);
		setMaximumSize(size);
		setMinimumSize(size);
		setOpaque(false);
	}

	public void paint(Graphics g) {
		super.paint(g);
		if(showMark){
			g.setFont(ViewConst.FONT_MARK);
			if (type == GameConst.CHESSBOARD_MARK_SOUTH)
				for (int i = 0; i < 15; i++) {
					g.drawString(GameConst.CHESS_POS_X[i], 
						GameConst.CHESSBOARD_MARK_SIZE + GameConst.CHESS_SIZE/2 - GameConst.CHESS_SIZE/7 + i* GameConst.CHESS_SIZE,
						10);
				}
			else if(type == GameConst.CHESSBOARD_MARK_EAST)
				for (int i = 0; i < 15; i++) {
					g.drawString(GameConst.CHESS_POS_Y[14-i], 0,
							GameConst.CHESSBOARD_MARK_SIZE 
									+ i * GameConst.CHESS_SIZE);
				}
		}
	}
	
	public void showMark(boolean showMark){
		this.showMark = showMark;
		repaint();
	}
}
