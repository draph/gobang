package com.efun.gobang.ui.chessboard;

import com.efun.gobang.constant.GameConst;
import java.awt.Color;
import java.awt.CardLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import javax.swing.SwingUtilities;
import com.efun.gobang.ui.ResultArt;
import javax.swing.JComponent;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Image;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.efun.gobang.util.Resource;

/**
 * 显示用户图片、名称、耗时与状态的面板，终局以单字印接替"思考中"。
 * 上下两栏呈镜像排列：上栏为 用时 / 名字+棋盒 / 思考中，下栏为 思考中 / 名字+棋盒 / 用时。
 * @author efun
 *
 */
public class InfoPanel extends JPanel{
	/** 棋盒图标的显示尺寸（接近原图 50:41 的宽高比） */
	private static final int PIC_WIDTH = 38;
	private static final int PIC_HEIGHT = 31;
	/** 状态点点动效的帧间隔（毫秒） */
	private static final int THINK_FRAME_MS = 400;
	/** 思考中：朱砂红，与终局印章同色系 */
	private static final Color THINK_COLOR = new Color(0xA8, 0x32, 0x2A);

	private JLabel picChessColor = new JLabel();
	private JLabel nameLabel = new JLabel();		//名称
	private JLabel timeNameLabel = new JLabel("用时："); 
	private JLabel timeLabel = new JLabel("00:00");	//时间
	private JLabel thinkLabel = new JLabel();		//思考中状态
	private final javax.swing.Timer thinkTimer = new javax.swing.Timer(THINK_FRAME_MS, e -> tickThink());
	private final CardLayout statusLayout = new CardLayout();
	private final JPanel statusPanel = new JPanel(statusLayout);
	private final ResultBadge resultBadge = new ResultBadge();
	private int thinkDots;
	private boolean thinking;

	public InfoPanel(int own){
		createPanel(own);
		setProperties();
	}
	
	private void createPanel(int own){
		this.setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		this.setOpaque(false);
		
		JPanel avatarNamePanel = new JPanel();
		avatarNamePanel.setOpaque(false);
		avatarNamePanel.setLayout(new FlowLayout(FlowLayout.RIGHT, 2, 0));
		
		JPanel timePanel = new JPanel();
		timePanel.setOpaque(false);
		timePanel.setLayout(new FlowLayout(FlowLayout.RIGHT, 2, 0));
		
		JPanel thinkPanel = new JPanel();
		thinkPanel.setOpaque(false);
		thinkPanel.setLayout(new FlowLayout(FlowLayout.RIGHT, 2, 0));
		
		avatarNamePanel.add(nameLabel);
		avatarNamePanel.add(picChessColor);
		timePanel.add(timeNameLabel);
		timePanel.add(timeLabel);
		resultBadge.bottomAligned = own == GameConst.OWN;
		thinkLabel.setVerticalAlignment(own == GameConst.OWN ? JLabel.BOTTOM : JLabel.TOP);
		statusPanel.setOpaque(false);
		statusPanel.add(thinkLabel, "thinking");
		statusPanel.add(resultBadge, "result");
		thinkPanel.add(statusPanel);
		
		add(Box.createVerticalStrut(5));
		if (own == GameConst.OWN) {
			// 下栏：思考中 / 名字+棋盒 / 用时
			add(thinkPanel);
			add(Box.createVerticalStrut(3));
			add(avatarNamePanel);
			add(Box.createVerticalStrut(3));
			add(timePanel);
		} else {
			// 上栏：用时 / 名字+棋盒 / 思考中
			add(timePanel);
			add(Box.createVerticalStrut(3));
			add(avatarNamePanel);
			add(Box.createVerticalStrut(3));
			add(thinkPanel);
		}
		add(Box.createVerticalGlue());
	}
	
	private void setProperties(){
		Font font = new Font("华文行楷", Font.PLAIN, 14);
		nameLabel.setFont(font);
		timeNameLabel.setFont(font);
		timeLabel.setFont(font);
		nameLabel.setForeground(Color.BLACK);
		timeNameLabel.setForeground(Color.BLACK);
		timeLabel.setForeground(Color.BLACK);
		thinkLabel.setFont(new Font("宋体", Font.PLAIN, 12));
		thinkLabel.setForeground(THINK_COLOR);
		// 固定状态行尺寸，避免空文本时高度缩小。
		thinkLabel.setHorizontalAlignment(JLabel.LEFT);
		FontMetrics thinkFm = thinkLabel.getFontMetrics(thinkLabel.getFont());
		// 固定预留印章区域；文字贴近棋盒，溅墨贴图的透明留白不参与可见边界。
		Dimension thinkSize = new Dimension(Math.max(96, thinkFm.stringWidth("思考中···") + 2),
				Math.max(130, thinkFm.getHeight()));
		statusPanel.setPreferredSize(thinkSize);
		// 固定“思考中”文字的起点，点数变化时保持左侧对齐。
		thinkLabel.setBorder(javax.swing.BorderFactory.createEmptyBorder(0,
				thinkSize.width - (thinkFm.stringWidth("思考中···") + 2), 0, 0));
		thinkLabel.setSize(thinkSize);
		thinkLabel.setPreferredSize(thinkSize);
		thinkLabel.setMinimumSize(thinkSize);
		thinkLabel.setMaximumSize(thinkSize);
		// 各行固定为首选高度，剩余空间由末尾 glue 吸收。
		for (Component comp : getComponents()) {
			if (comp instanceof JPanel) {
				JPanel row = (JPanel) comp;
				row.setMaximumSize(new Dimension(Short.MAX_VALUE, row.getPreferredSize().height));
			}
		}
		Dimension size = new Dimension(100, 200);
		setSize(size); 
		setPreferredSize(size);
		setMaximumSize(size);
		setMinimumSize(size);
	}

	public void setPicChessColor(String imgPath) {
		picChessColor.setIcon(new ImageIcon(Resource.getImage(imgPath).getImage().getScaledInstance(PIC_WIDTH,
                PIC_HEIGHT, Image.SCALE_SMOOTH)));
	}

	/**
	 * 设置该方是否处于"思考中"状态：轮到该方下棋时显示，其余时候隐藏
	 */
	public void setThinking(boolean thinking) {
		if (this.thinking == thinking) {
			return;
		}
		this.thinking = thinking;
		thinkDots = 0;
		if (thinking) {
			thinkLabel.setText("思考中");
			thinkTimer.start();
		} else {
			thinkTimer.stop();
			thinkLabel.setText("");
		}
	}

	/** 在“思考中”后循环显示 0 到 3 个点 */
	private void tickThink() {
		thinkDots = (thinkDots + 1) % 4;
		StringBuilder text = new StringBuilder("思考中");
		for (int i = 0; i < thinkDots; i++) {
			text.append('·');
		}
		thinkLabel.setText(text.toString());
	}

	/** 结果文字为空时显示思考状态；切换状态时保持姓名和用时的位置。 */
	public void setResult(String text) {
		resultBadge.text = text;
		statusLayout.show(statusPanel, text.isEmpty() ? "thinking" : "result");
		resultBadge.repaint();
	}

	public void setResultProgress(float progress) {
		resultBadge.progress = progress;
		resultBadge.repaint();
	}

	/** 在共同父面板绘制，让溅墨可以进入左栏与棋盘之间的留白。 */
	public void paintResult(Graphics2D g, Component canvas, float centerX) {
		if (!resultBadge.text.isEmpty() && resultBadge.isVisible()) {
			Point origin = SwingUtilities.convertPoint(resultBadge, 0, 0, canvas);
			ResultArt.paintPlayerSeal(g, centerX, origin.y + resultBadge.centerY(),
					resultBadge.text, resultBadge.progress);
		}
	}

	public void setResultOverlayEnabled(boolean enabled) {
		resultBadge.overlayEnabled = enabled;
		resultBadge.repaint();
	}

	private static class ResultBadge extends JComponent {
		private String text = "";
		private float progress = 1f;
		private boolean bottomAligned;
		private boolean overlayEnabled;

		@Override
		protected void paintComponent(Graphics g) {
			if (!overlayEnabled && !text.isEmpty()) {
				// 溅墨贴图非透明范围为 x=73..399、y=170..491（480×640）。
				// 放大后的可见溅墨半高不超过 44，分别靠近上栏/下栏棋盒。
				float cy = centerY();
				ResultArt.paintPlayerSeal((Graphics2D) g, getWidth() / 2f, cy, text, progress);
			}
		}
		private float centerY() {
			return bottomAligned ? getHeight() - 44f : 44f;
		}

	}

	public void setName(String name) {
		nameLabel.setText(name);
	}

	public void setTimeLabel(String time) {
		timeLabel.setText(time);
	}
	
	
}
