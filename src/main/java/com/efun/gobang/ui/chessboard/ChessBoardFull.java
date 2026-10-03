package com.efun.gobang.ui.chessboard;

import com.efun.gobang.animation.ResultStampAnimation;
import com.efun.gobang.animation.WinLineAnimation;
import com.efun.gobang.constant.GameConst;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.ui.base.ImagePanel;
import com.efun.gobang.ui.factory.ComponentFactory;

/**
 * @description: 包含坐标的棋盘
 * @author: efun
 * @create: 2019/8/12 19:04
 */
public class ChessBoardFull extends ImagePanel{
	ChessBoardMarkPanel markN,markS,markW,markE;
	public ChessBoardFull(){
		super(null, GameConst.CHESSBOARD_FULL_SIZE,GameConst.CHESSBOARD_FULL_SIZE);
		createChessBoardFull();
		setProperties();
		showOrHideMark();
	}
	
	private void createChessBoardFull(){
		markN = new ChessBoardMarkPanel(GameConst.CHESSBOARD_MARK_NORTH);
		markS = new ChessBoardMarkPanel(GameConst.CHESSBOARD_MARK_SOUTH);
		markW = new ChessBoardMarkPanel(GameConst.CHESSBOARD_MARK_WEST);
		markE = new ChessBoardMarkPanel(GameConst.CHESSBOARD_MARK_EAST);
		setLayout(new BorderLayout());
		add(ComponentFactory.getChessBoard(),BorderLayout.CENTER);
		add(markW,BorderLayout.WEST);
		add(markE,BorderLayout.EAST);
		add(markN,BorderLayout.NORTH);
		add(markS,BorderLayout.SOUTH);
	}
	
	private void setProperties(){
		Dimension size = new Dimension(GameConst.CHESSBOARD_FULL_SIZE,GameConst.CHESSBOARD_FULL_SIZE);
		setSize(size);
		setPreferredSize(size);
		setMaximumSize(size);
		setMinimumSize(size);
		setOpaque(false);
	}
	
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
	}

	@Override
	public void paint(Graphics g) {
		super.paint(g);
		WinLineAnimation.paintOverlay((Graphics2D) g, getWidth(), getHeight());
		ResultStampAnimation.paintOverlay((Graphics2D) g, getWidth(), getHeight());
	}
	
	@Override
	public void refreshBackground(String imgPath) {
		super.refreshBackground(imgPath);
		repaint();
	}
	
	/**
	 * 是否显示棋盘坐标
	 */
	public void showOrHideMark(){
		markN.showMark(GlobalParams.mark);
		markS.showMark(GlobalParams.mark);
		markW.showMark(GlobalParams.mark);
		markE.showMark(GlobalParams.mark);
	}
}
