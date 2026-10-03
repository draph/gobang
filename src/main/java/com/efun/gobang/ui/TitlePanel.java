package com.efun.gobang.ui;

import com.efun.gobang.ui.dialog.AppDialogs;
import com.efun.gobang.ui.constant.ViewConst;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JFrame;
import javax.swing.JLabel;

import com.efun.gobang.animation.Invoker;
import com.efun.gobang.app.AppContext;
import com.efun.gobang.config.ChessConfig;
import com.efun.gobang.constant.GameConst;
import com.efun.gobang.control.ReplayController;
import com.efun.gobang.media.MusicThread;
import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.record.ChessRecord;
import com.efun.gobang.ui.base.IconButton;
import com.efun.gobang.ui.base.ImageLabel;
import com.efun.gobang.ui.base.MusicNameLabel;
import com.efun.gobang.ui.base.TextButton;
import com.efun.gobang.ui.base.Toast;
import com.efun.gobang.ui.base.VectorIcon;
import com.efun.gobang.ui.factory.ComponentFactory;
import com.efun.gobang.ui.popwin.style.DifficultySelectWindow;
import com.efun.gobang.ui.popwin.style.ModeSelectWindow;
import com.efun.gobang.ui.popwin.style.MusicSelectWindow;
import com.efun.gobang.ui.popwin.style.SettingWindow;
import com.efun.gobang.ui.popwin.style.StyleChangeWindow;

/**
 * @description: 标题栏
 * @author: efun
 * @create: 2019/8/12 20:16
 */
@lombok.extern.slf4j.Slf4j
public class TitlePanel extends Box{
	private static final Color LABEL_COLOR_MODE = new Color(80, 80, 80);
	private static final Color LABEL_COLOR_DIFFICULTY = new Color(100, 100, 100);

	private IconButton btnChangeStyle, btnMin, btnClose, btnSetting, btnMusic, btnSound;
	private boolean popupStateBound;
	private MusicNameLabel lblMusicName;
	private TextButton labMode;
	private TextButton labDifficulty;
	
	public TitlePanel(int axis){
		super(axis);
		createTitlePanel();
		setProperties();
		addAction();
		updateModeBtn();
	}
	
	private void createTitlePanel(){
		ImageLabel logo = new ImageLabel(ViewConst.IMG_LOGO, 20, 20);
		JLabel title = new JLabel(" " + ViewConst.TEXT_TITLE);
		
    	btnChangeStyle = new IconButton(VectorIcon.Glyph.PALETTE, 22, 20, 16);
    	btnChangeStyle.setToolTipText("更改外观");
		
    	btnMin = new IconButton(VectorIcon.Glyph.MINIMIZE, 22, 20, 16);
    	btnMin.setToolTipText("最小化");
    	
    	btnClose = new IconButton(VectorIcon.Glyph.CLOSE, 22, 20, 16);
    	btnClose.setToolTipText("关闭");
    	btnClose.setDanger(true);
    	
    	btnSetting = new IconButton(VectorIcon.Glyph.GEAR, 22, 20, 16);
    	btnSetting.setToolTipText("设置");
    	
    	btnSound = new IconButton(VectorIcon.Glyph.SPEAKER_OFF, 20, 20, 16);
    	setSoundBtn();
    	
    	btnMusic = new IconButton(VectorIcon.Glyph.MUSIC_OFF, 20, 20, 16);
    	
    	lblMusicName = new MusicNameLabel();
    	lblMusicName.setFont(lblMusicName.getFont().deriveFont(java.awt.Font.BOLD, 12f));
    	lblMusicName.setIconTextGap(4);
    	lblMusicName.setToolTipText("点击选择音乐");
    	lblMusicName.setOnClick(this::openMusicSelectWindow);
    	MusicThread.getInstance().setMusicLabel(lblMusicName);
    	
    	setMusicBtn();
    	
    	initModeBtn();
    	initDifficultyBtn();

    	add(logo);
		add(title);
		add(Box.createHorizontalGlue());
		add(labMode);
		add(Box.createHorizontalStrut(5));
		add(labDifficulty);
		add(Box.createHorizontalStrut(14));
		add(lblMusicName);
		add(Box.createHorizontalStrut(5));
		add(btnMusic);
		add(Box.createHorizontalStrut(10));
		add(btnSound);
		add(Box.createHorizontalStrut(8));
		add(btnChangeStyle);
		add(Box.createHorizontalStrut(2));
		add(btnSetting);
		add(Box.createHorizontalStrut(2));
		add(btnMin);
		add(btnClose);
		this.setBorder(BorderFactory.createEtchedBorder());
	}
	
	private void initModeBtn() {
		labMode = new TextButton("AI");
		labMode.setFont(labMode.getFont().deriveFont(java.awt.Font.BOLD, 12f));
		labMode.setNormalColor(LABEL_COLOR_MODE);
		labMode.setToolTipText("点击选择模式");
		labMode.setOnClick(this::openModeSelectWindow);
	}

	/**
	 * 打开/收起模式选择弹窗（选择后才切换模式）
	 */
	private void openModeSelectWindow() {
		bindPopupState();
		ModeSelectWindow modeWin = ComponentFactory.getModeSelectWindow();
		if (modeWin.isVisible()) {
			modeWin.close();
			return;
		}
		closeDropdowns();
		Point btnLoc = labMode.getLocationOnScreen();
		modeWin.setLocation(btnLoc.x, btnLoc.y + labMode.getHeight());
		modeWin.setVisible(true);
	}

	/**
	 * 打开/收起难度选择弹窗
	 */
	private void openDifficultySelectWindow() {
		bindPopupState();
		DifficultySelectWindow win = ComponentFactory.getDifficultySelectWindow();
		if (win.isVisible()) {
			win.close();
			return;
		}
		closeDropdowns();
		Point btnLoc = labDifficulty.getLocationOnScreen();
		win.setLocation(btnLoc.x, btnLoc.y + labDifficulty.getHeight());
		win.setVisible(true);
	}

	/**
	 * 打开/收起音乐选择弹窗
	 */
	private void openMusicSelectWindow() {
		bindPopupState();
		MusicSelectWindow win = ComponentFactory.getMusicSelectWindow();
		if (win.isVisible()) {
			win.close();
			return;
		}
		closeDropdowns();
		Point btnLoc = lblMusicName.getLocationOnScreen();
		win.setLocation(btnLoc.x, btnLoc.y + lblMusicName.getHeight());
		win.setVisible(true);
	}

	/**
	 * 关闭所有下拉选择弹窗，避免同时展开互相重叠
	 */
	private void closeDropdowns() {
		ComponentFactory.getMusicSelectWindow().close();
		ComponentFactory.getStyleChangeWindow().close();
		ComponentFactory.getDifficultySelectWindow().close();
		ComponentFactory.getModeSelectWindow().close();
	}

	public void selectMode(int targetMode) {
		int currentMode = ChessRecord.getInstance().getMode();
		if (targetMode == currentMode) {
			return;
		}

		if (!exitReplayForModeSwitch()) {
			return;
		}

        if (ChessRecord.getInstance().getStatus() == GameConst.STATE_START
                || ChessRecord.getInstance().getStatus() == GameConst.STATE_PAUSE) {
			boolean confirm = AppDialogs.confirm(ComponentFactory.getGobang(), "切换模式", "当前对局正在进行，切换模式将终止当前对局，是否确认？", AppDialogs.Action.SWITCH_MODE, "切换模式", "取消");
			if (!confirm) {
				return;
			}
		}

        try {
            java.util.Objects.requireNonNull(AppContext.getInstance().getChessCtrl(),
                    "对局控制器未初始化").changeMode(targetMode);
        } catch (RuntimeException e) {
            log.error("切换模式失败", e);
            AppDialogs.message(ComponentFactory.getGobang(), "切换模式", "切换模式失败，请重试", AppDialogs.Kind.ERROR);
            return;
        }
		Toast.show(ComponentFactory.getGobang(),
			targetMode == GameConst.MODE_AI ? "已切换到人机模式" : "已切换到双人模式");
	}

	/**
	 * 切换模式前退出复盘：先确认，取消则中止本次模式切换
	 * @return true-可以继续切换模式，false-用户取消
	 */
	private boolean exitReplayForModeSwitch() {
        ReplayController replay = AppContext.getInstance().getReplayController();
        if (replay == null || !replay.isActive()) return true;
        return AppDialogs.confirm(ComponentFactory.getGobang(), "切换模式", "正在复盘，切换模式将退出复盘，是否继续？", AppDialogs.Action.SWITCH_MODE, "切换模式", "取消");
	}

    public void updateModeBtn() {
		boolean isAI = ChessRecord.getInstance().getMode() == GameConst.MODE_AI;
		labMode.setText(isAI ? "AI" : "1v1");
		labMode.setToolTipText("点击选择模式");
		labDifficulty.setVisible(isAI);
		updateDifficultyBtn();
	}

	private void initDifficultyBtn() {
		labDifficulty = new TextButton("业余");
		labDifficulty.setFont(labDifficulty.getFont().deriveFont(java.awt.Font.BOLD, 12f));
		labDifficulty.setNormalColor(LABEL_COLOR_DIFFICULTY);
		labDifficulty.setToolTipText("点击选择难度");
		labDifficulty.setOnClick(this::openDifficultySelectWindow);
	}

	public void updateDifficultyBtn() {
		boolean isAI = ChessRecord.getInstance().getMode() == GameConst.MODE_AI;
		if (isAI) {
			com.efun.gobang.ai.Difficulty diff =
				com.efun.gobang.ai.Difficulty.fromId(GlobalParams.difficulty);
			labDifficulty.setText(diff.name);
			labDifficulty.setToolTipText("难度：" + diff.name + "，点击切换");
		}
	}

	private void setProperties(){
		Dimension size = new Dimension(ViewConst.GOBANG_WIDTH, 20);
		setSize(size); 
		setPreferredSize(size);
		setMaximumSize(size);
		setMinimumSize(size);
		setOpaque(false);
		setBorder(BorderFactory.createEmptyBorder());
	}
	
	private void addAction(){
		btnSound.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent arg0) {
				GlobalParams.sound = !GlobalParams.sound;
				setSoundBtn();
			}
		});
		
		btnMusic.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent arg0) {
				GlobalParams.music = !GlobalParams.music;
				setMusicBtn();
			}
		});
		
		btnChangeStyle.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent arg0) {
				bindPopupState();
				StyleChangeWindow styleWin = ComponentFactory.getStyleChangeWindow();
				if (styleWin.isVisible()) {
					styleWin.close();
					return;
				}
				closeDropdowns();
				Point btnLoc = btnChangeStyle.getLocationOnScreen();
				styleWin.setLocation(btnLoc.x, btnLoc.y + btnChangeStyle.getHeight());
				Invoker.show(styleWin);
			}
		});
		
		btnSetting.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent arg0) {
				bindPopupState();
				ComponentFactory.getMusicSelectWindow().close();
				// 窗口布局会根据设置侧栏的可见性和屏幕宽度调整棋谱侧栏。
				SettingWindow settingWin = ComponentFactory.getSettingWindow();
				if (settingWin.isVisible()) {
					settingWin.close();
				} else {
					settingWin.open();
				}
			}
		});
		
		btnMin.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent arg0) {
				ComponentFactory.getGobang().setExtendedState(JFrame.ICONIFIED);
			}
		});
		
		btnClose.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent arg0) {
				confirmExit();
			}
		});
	}

	/**
	 * 退出前先询问，确认后才保存配置并关闭程序
	 */
	public void confirmExit() {
		boolean playing = ChessRecord.getInstance().getStatus() == GameConst.STATE_START;
		String message = playing
				? "当前对局正在进行，退出将结束对局，确定要退出游戏吗？"
				: "确定要退出游戏吗？";
		boolean confirm = AppDialogs.confirm(ComponentFactory.getGobang(), "退出游戏", message, AppDialogs.Action.EXIT, "退出游戏", "取消");
		if (!confirm) {
			return;
		}
		GlobalParams.syncToConfig();
		ChessConfig.getInstance().saveConfig();
		System.exit(0);
	}

	
	/**
	 * 绑定弹窗可见性到按钮高亮：无论窗口以何种方式打开/关闭，
	 * 按钮都会同步显示选中状态（只绑定一次）。
	 */
	private void bindPopupState(){
		if (popupStateBound) {
			return;
		}
		popupStateBound = true;

		StyleChangeWindow styleWin = ComponentFactory.getStyleChangeWindow();
		styleWin.addComponentListener(new ComponentAdapter() {
			@Override
			public void componentShown(ComponentEvent e) {
				btnChangeStyle.setActive(true);
			}
			@Override
			public void componentHidden(ComponentEvent e) {
				btnChangeStyle.setActive(false);
			}
		});

		SettingWindow settingWin = ComponentFactory.getSettingWindow();
		settingWin.addComponentListener(new ComponentAdapter() {
			@Override
			public void componentShown(ComponentEvent e) {
				btnSetting.setActive(true);
			}
			@Override
			public void componentHidden(ComponentEvent e) {
				btnSetting.setActive(false);
			}
		});

		ModeSelectWindow modeWin = ComponentFactory.getModeSelectWindow();
		modeWin.addComponentListener(new ComponentAdapter() {
			@Override
			public void componentShown(ComponentEvent e) {
				labMode.setActive(true);
			}
			@Override
			public void componentHidden(ComponentEvent e) {
				labMode.setActive(false);
			}
		});

		DifficultySelectWindow difficultyWin = ComponentFactory.getDifficultySelectWindow();
		difficultyWin.addComponentListener(new ComponentAdapter() {
			@Override
			public void componentShown(ComponentEvent e) {
				labDifficulty.setActive(true);
			}
			@Override
			public void componentHidden(ComponentEvent e) {
				labDifficulty.setActive(false);
			}
		});

		MusicSelectWindow musicWin = ComponentFactory.getMusicSelectWindow();
		musicWin.addComponentListener(new ComponentAdapter() {
			@Override
			public void componentShown(ComponentEvent e) {
				lblMusicName.setActive(true);
			}
			@Override
			public void componentHidden(ComponentEvent e) {
				lblMusicName.setActive(false);
			}
		});
	}
	
	private void setMusicBtn(){
		boolean on = GlobalParams.music;
		btnMusic.setGlyph(on ? VectorIcon.Glyph.MUSIC : VectorIcon.Glyph.MUSIC_OFF);
		btnMusic.setSelected(on);
		btnMusic.setToolTipText(on ? "音乐开" : "音乐关");
		if(on){
			lblMusicName.setVisible(true);
			MusicThread mt = MusicThread.getInstance();
			mt.setMusicLabel(lblMusicName);
			mt.start();
		} else {
			lblMusicName.setVisible(false);
			MusicThread.getInstance().stopMusic();
		}
	}

	private void setSoundBtn(){
		boolean on = GlobalParams.sound;
		btnSound.setGlyph(on ? VectorIcon.Glyph.SPEAKER : VectorIcon.Glyph.SPEAKER_OFF);
		btnSound.setSelected(on);
		btnSound.setToolTipText(on ? "音效开" : "音效关");
	}
}
