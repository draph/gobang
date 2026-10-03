package com.efun.gobang.ui.chessboard;

import com.efun.gobang.ui.constant.ViewConst;
import com.efun.gobang.constant.GameConst;
import java.awt.Dimension;

import javax.swing.Box;
import javax.swing.JPanel;

import com.efun.gobang.ui.factory.ComponentFactory;

/**
 * @description: 包含对战双方信息和坐标的棋盘
 * @author: efun
 * @create: 2019/8/12 19:04
 */
public class ChessBoardPanel extends JPanel{
	public ChessBoardPanel(){
		createChessBoardPanel();
		setProperties();
	}
	
	private void createChessBoardPanel(){
		this.add(ComponentFactory.getChessBoardFull());
	}
	
	private void setProperties(){
		Dimension size = new Dimension(GameConst.CHESSBOARD_SIZE, ViewConst.GOBANG_HEIGHT);
		setSize(size); 
		setPreferredSize(size);
		setMaximumSize(size);
		setMinimumSize(size);
		setOpaque(false);
	}

}
