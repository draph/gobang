package com.efun.gobang.ui.factory;

import com.efun.gobang.app.AppContext;
import com.efun.gobang.ui.ControlPanel;
import com.efun.gobang.ui.GobangFrame;
import com.efun.gobang.ui.GobangPanel;
import com.efun.gobang.ui.LeftPanel;
import com.efun.gobang.ui.TitlePanel;
import com.efun.gobang.ui.chessboard.ChessBoard;
import com.efun.gobang.ui.chessboard.ChessBoardFull;
import com.efun.gobang.ui.popwin.ChessRecordWindow;
import com.efun.gobang.ui.popwin.style.DifficultySelectWindow;
import com.efun.gobang.ui.popwin.style.ModeSelectWindow;
import com.efun.gobang.ui.popwin.style.MusicSelectWindow;
import com.efun.gobang.ui.popwin.style.SettingWindow;
import com.efun.gobang.ui.popwin.style.StyleChangeWindow;

/**
 * 缓存并按需创建共享的 Swing 组件；棋盘由 AppContext 提供，主窗口由构造函数注册。
 */
public class ComponentFactory {
    private static GobangFrame gobang = null;
    private static ChessBoardFull chessBoardFull = null;
    private static GobangPanel gobangPanel = null;
    private static StyleChangeWindow styChangeWindow = null;
    private static LeftPanel leftPanel = null;
	private static ChessRecordWindow chessRecordWindow = null;
	private static MusicSelectWindow musicSelectWindow = null;
	private static SettingWindow settingWindow = null;
	private static DifficultySelectWindow difficultySelectWindow = null;
	private static ModeSelectWindow modeSelectWindow = null;

	/**
	 * 由 GobangFrame 构造函数注册当前主窗口
	 */
	public static void setGobang(GobangFrame frame) {
		gobang = frame;
	}

	public static MusicSelectWindow getMusicSelectWindow() {
		if (musicSelectWindow == null)
			musicSelectWindow = new MusicSelectWindow();
		return musicSelectWindow;
	}
	
	public static SettingWindow getSettingWindow() {
		if (settingWindow == null)
			settingWindow = new SettingWindow();
		return settingWindow;
	}

	public static ChessBoard getChessBoard() {
		ChessBoard chessBoard = AppContext.getInstance().getChessBoard();
		if (chessBoard == null)
			throw new IllegalStateException("ChessBoard not initialized");
		return chessBoard;
	}

    /** 只读取已创建的界面；状态操作不得隐式创建窗口。 */
    public static GobangPanel getExistingGobangPanel() { return gobangPanel; }
    public static LeftPanel getExistingLeftPanel() { return leftPanel; }

    public static ChessBoardFull getChessBoardFull() {
        if (chessBoardFull == null)
            chessBoardFull = new ChessBoardFull();
        return chessBoardFull;
    }

    public static GobangPanel getGobangPanel() {
        if (gobangPanel == null)
            gobangPanel = new GobangPanel();
        return gobangPanel;
    }

	public static GobangFrame getGobang() {
		if (gobang == null)
			throw new IllegalStateException("GobangFrame not initialized");
		return gobang;
	}

    public static StyleChangeWindow getStyleChangeWindow() {
        if (styChangeWindow == null)
            styChangeWindow = new StyleChangeWindow();
        return styChangeWindow;
    }

    public static ChessRecordWindow getChessRecordWindow() {
        if (chessRecordWindow == null)
            chessRecordWindow = new ChessRecordWindow();
        return chessRecordWindow;
    }

    public static LeftPanel getLeftPanel() {
        if (leftPanel == null)
            leftPanel = new LeftPanel();
        return leftPanel;
    }
    
    public static ControlPanel getControlPanel() {
        GobangPanel panel = getGobangPanel();
        return panel != null ? panel.getControlPanel() : null;
    }

    public static DifficultySelectWindow getDifficultySelectWindow() {
        if (difficultySelectWindow == null)
            difficultySelectWindow = new DifficultySelectWindow();
        return difficultySelectWindow;
    }

    public static ModeSelectWindow getModeSelectWindow() {
        if (modeSelectWindow == null)
            modeSelectWindow = new ModeSelectWindow();
        return modeSelectWindow;
    }

    public static TitlePanel getTitlePanel() {
        GobangPanel panel = getGobangPanel();
        return panel != null ? panel.getTitlePanel() : null;
    }
}
