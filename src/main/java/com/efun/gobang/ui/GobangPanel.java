package com.efun.gobang.ui;

import com.efun.gobang.ui.constant.ViewConst;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import javax.swing.SwingUtilities;
import com.efun.gobang.constant.GameConst;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BoxLayout;
import javax.swing.JPanel;

import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.ui.base.ImagePanel;
import com.efun.gobang.ui.chessboard.ChessBoardPanel;
import com.efun.gobang.util.GlobalAction;
import com.efun.gobang.ui.factory.ComponentFactory;

@SuppressWarnings("serial")
	public class GobangPanel extends ImagePanel{
	private static final String CARD_CONTROL = "control";
	private static final String CARD_REPLAY = "replay";

	private ControlPanel controlPanel;
	private ReplayPanel replayPanel;
	private CardLayout statusLayout;
	private JPanel statusPanel;
	private TitlePanel titlePanel;
	
	public GobangPanel() {
		super(ViewConst.IMGS_BG[GlobalParams.bgId]);
		createGobangPanel();
	}
	
	private void createGobangPanel(){
		this.setLayout(new BorderLayout());
		addTitlePanel();		//加入菜单
		addLeftPanel();		//加入左面板
		addStatusPanel();	//加入状态面板
		addChessBoardPanel();	//加入棋盘面板
		addMouseDraggedAction();
		
	}

	/**
	 * 加入标题栏
	 */
	private void addTitlePanel(){
		titlePanel = new TitlePanel(BoxLayout.X_AXIS);
		this.add(titlePanel,BorderLayout.NORTH);
	}
	
	public TitlePanel getTitlePanel() {
		return titlePanel;
	}
	
	/**
	 * 加入左面板
	 */
	private void addLeftPanel(){
		this.add(ComponentFactory.getLeftPanel(),BorderLayout.WEST);
		ComponentFactory.getLeftPanel().setResultOverlayEnabled(true);
	}
	
	/**
	 * 加入状态面板：右侧同一位置承载操作面板与复盘面板，通过 CardLayout 切换
	 */
	private void addStatusPanel(){
		controlPanel = new ControlPanel();
		replayPanel = new ReplayPanel();
		statusLayout = new CardLayout();
		statusPanel = new JPanel(statusLayout);
		statusPanel.setOpaque(false);
		statusPanel.add(controlPanel, CARD_CONTROL);
		statusPanel.add(replayPanel, CARD_REPLAY);
		Dimension size = new Dimension(145, ViewConst.GOBANG_HEIGHT);
		statusPanel.setSize(size);
		statusPanel.setPreferredSize(size);
		statusPanel.setMaximumSize(size);
		statusPanel.setMinimumSize(size);
		this.add(statusPanel,BorderLayout.EAST);
	}
	
	public ControlPanel getControlPanel() {
		return controlPanel;
	}

	public ReplayPanel getReplayPanel() {
		return replayPanel;
	}

	/**
	 * 切换到复盘面板
	 */
	public void showReplayPanel() {
		statusLayout.show(statusPanel, CARD_REPLAY);
		replayPanel.refresh();
		ComponentFactory.getLeftPanel().updateTurn();
	}

	/**
	 * 切换回操作面板
	 */
	public void showControlPanel() {
		statusLayout.show(statusPanel, CARD_CONTROL);
		controlPanel.updateControlPanel();
		ComponentFactory.getLeftPanel().updateTurn();
	}
	
	/**
	 * 加入棋盘
	 */
	private void addChessBoardPanel(){
		JPanel chessBoardPanel = new ChessBoardPanel();
		this.add(chessBoardPanel,BorderLayout.CENTER);
	}
	
	@Override
	public void paintChildren(Graphics g) {
		super.paintChildren(g);
		LeftPanel left = ComponentFactory.getLeftPanel();
		var board = ComponentFactory.getChessBoard();
		if (!SwingUtilities.isDescendingFrom(left, this)
				|| !SwingUtilities.isDescendingFrom(board, this)) {
			return;
		}
		Point leftEdge = SwingUtilities.convertPoint(left, 0, 0, this);
		Point gridEdge = SwingUtilities.convertPoint(board, GameConst.CHESS_SIZE / 2, 0, this);
		if (gridEdge.x <= leftEdge.x) {
			return;
		}
		Graphics2D g2 = (Graphics2D) g.create();
		// 以窗口左侧至第一条棋盘线的视觉区域为准，不移动任何布局组件。
		g2.clipRect(leftEdge.x, left.getY(), gridEdge.x - leftEdge.x, left.getHeight());
		left.paintResults(g2, this, (leftEdge.x + gridEdge.x) / 2f);
		g2.dispose();
	}

	/**
	 * 刷新背景
	 */
	public void refreshBackground(String imgPath) {
		super.refreshBackground(imgPath);
		ComponentFactory.getChessRecordWindow().refreshBackground(imgPath);
		ComponentFactory.getSettingWindow().refreshBackground(imgPath);
		repaint();
	}
	
	int gobangX,gobangY;	//程序窗口左上角坐标
	int mouseX,mouseY;		//鼠标坐标
	private void addMouseDraggedAction(){
		this.addMouseMotionListener(new MouseAdapter() {
			int newMouseX,newMouseY;	//鼠标坐标 new
			@Override
			public void mouseDragged(MouseEvent e) {
				newMouseX = e.getX();
				newMouseY = e.getY();
				gobangX += newMouseX-mouseX; 
				gobangY += newMouseY-mouseY;
				ComponentFactory.getGobang().setLocation(gobangX,gobangY);
				
			}
		});
		
		this.addMouseListener(new MouseAdapter(){
			@Override
			public void mousePressed(MouseEvent e) {
				gobangX = ComponentFactory.getGobang().getX();
				gobangY = ComponentFactory.getGobang().getY();
				mouseX = e.getX();
				mouseY = e.getY();
				GlobalAction.closeAllWindows();
			}
		});
	}
	
}
