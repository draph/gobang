package com.efun.gobang.app;

import com.efun.gobang.ai.AIController;
import com.efun.gobang.control.ChessCtrl;
import com.efun.gobang.control.ReplayController;
import com.efun.gobang.record.ChessRecord;
import com.efun.gobang.ui.chessboard.ChessBoard;
import com.efun.gobang.ui.LeftPanel;
import com.efun.gobang.ui.factory.ComponentFactory;
import com.efun.gobang.ui.popwin.ChessRecordWindow;

/**
 * 创建核心组件，并连接棋盘、对局控制器、AI 和复盘控制器。
 */
public class AppContext {
    private static AppContext instance;
    
    private ChessRecord chessRecord;
    private ChessBoard chessBoard;
    private ChessRecordWindow recordWindow;
    private ChessCtrl chessCtrl;
    private AIController aiController;
    private ReplayController replayController;
    
    private AppContext() {}
    
    public static synchronized AppContext getInstance() {
        if (instance == null) {
            instance = new AppContext();
        }
        return instance;
    }
    
    /**
     * 资源加载后由 Splash 在 EDT 上初始化核心组件
     */
    public synchronized void init() {
        if (chessBoard != null) return;  // 防止重复初始化
        chessRecord = ChessRecord.getInstance();
        
        // 控制器需要引用棋盘，先创建棋盘，最后再注入控制器并初始化棋格。
        chessBoard = new ChessBoard(null);
        recordWindow = ComponentFactory.getChessRecordWindow();  // 与界面共用同一个棋谱组件
        chessCtrl = new ChessCtrl(chessRecord, chessBoard, recordWindow);
        aiController = new AIController(chessRecord, chessCtrl);
        chessCtrl.setAiController(aiController);
        replayController = new ReplayController(chessRecord, chessBoard, recordWindow, chessCtrl);
        chessCtrl.setReplayController(replayController);
        chessBoard.initialize(chessCtrl);
    }
    
    public ChessCtrl getChessCtrl() {
        return chessCtrl;
    }
    
    public ChessBoard getChessBoard() {
        return chessBoard;
    }
    
    public ChessRecordWindow getRecordWindow() {
        return recordWindow;
    }
    
    public ChessRecord getChessRecord() {
        return chessRecord;
    }
    
    public AIController getAiController() {
        return aiController;
    }

    public ReplayController getReplayController() {
        return replayController;
    }
    
    public LeftPanel getLeftPanel() {
        return ComponentFactory.getLeftPanel();
    }
}
