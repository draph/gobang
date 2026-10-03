package com.efun.gobang.ui.chessboard;

import com.efun.gobang.animation.WinLineAnimation;
import com.efun.gobang.constant.GameConst;
import com.efun.gobang.control.ChessCtrl;
import com.efun.gobang.record.ChessProperties;
import com.efun.gobang.record.ChessRecord;
import com.efun.gobang.ui.factory.ComponentFactory;
import com.efun.gobang.util.ChessUtil;
import lombok.extern.slf4j.Slf4j;

import java.awt.BasicStroke;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.util.List;

import javax.swing.JPanel;

/**
 * 棋盘
 */
@Slf4j
public class ChessBoard extends JPanel {
    private ChessLabel chesses[][] = new ChessLabel[15][15];
    private ChessCtrl chessCtrl;
    private boolean initialized = false;

    /**
     * 构造函数，接收 ChessCtrl 参数
     * @param ctrl 控制器，可为 null（延迟初始化）
     */
    public ChessBoard(ChessCtrl ctrl) {
        this.chessCtrl = ctrl;
        createChessBoard();
        if (ctrl != null) {
            initChessBoard();
            initialized = true;
        }
    }

    /**
     * 由 AppContext 调用，补充注入控制器并初始化
     */
    public void initialize(ChessCtrl ctrl) {
        this.chessCtrl = ctrl;
        if (!initialized) {
            initChessBoard();
            initialized = true;
        }
    }

    /**
     * 获取控制器（供 ChessLabel 使用）
     */
    public ChessCtrl getChessCtrl() {
        return chessCtrl;
    }

    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        drawChessBoard(g);
    }

    public ChessLabel[][] getChessLabel() {
        return chesses;
    }

    /**
     * 绘制棋盘
     */
    private void drawChessBoard(Graphics g) {
        // 绘制天元
        drawStarPoint(8, 8, g);
        // 绘制星
        drawStarPoint(4, 4, g);
        drawStarPoint(12, 12, g);
        drawStarPoint(12, 4, g);
        drawStarPoint(4, 12, g);
        // 绘制棋盘
        for (int i = 0; i < 15; i++) {
            g.drawLine(GameConst.CHESS_SIZE / 2, GameConst.CHESS_SIZE / 2 + i * GameConst.CHESS_SIZE,
                    14 * GameConst.CHESS_SIZE + GameConst.CHESS_SIZE / 2, GameConst.CHESS_SIZE / 2 + i * GameConst.CHESS_SIZE);
            g.drawLine(GameConst.CHESS_SIZE / 2 + i * GameConst.CHESS_SIZE, GameConst.CHESS_SIZE / 2,
                    GameConst.CHESS_SIZE / 2 + i * GameConst.CHESS_SIZE, 14 * GameConst.CHESS_SIZE + GameConst.CHESS_SIZE / 2);
        }
    }

    /**
     * 在指定位置绘制圆点
     */
    private void drawStarPoint(int i, int j, Graphics g) {
        i--; j--;
        g.drawOval(i * GameConst.CHESS_SIZE + GameConst.CHESS_SIZE / 2 - 3,
                j * GameConst.CHESS_SIZE + GameConst.CHESS_SIZE / 2 - 3, 7, 7);
        g.fillOval(i * GameConst.CHESS_SIZE + GameConst.CHESS_SIZE / 2 - 3,
                j * GameConst.CHESS_SIZE + GameConst.CHESS_SIZE / 2 - 3, 7, 7);
        ((Graphics2D) g).setStroke(new BasicStroke(2));
    }

    /**
     * 创建棋盘
     */
    private void createChessBoard() {
        Dimension size = new Dimension(GameConst.CHESSBOARD_SIZE,
                GameConst.CHESSBOARD_SIZE);
        setSize(size);
        setPreferredSize(size);
        setMaximumSize(size);
        setMinimumSize(size);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setLayout(new GridLayout(15, 15));
        setOpaque(false);
    }

    /**
     * 初始化棋盘
     */
	private void initChessBoard() {
		ChessRecord.getInstance().clearChess();
		for (int i = 0; i < 15; i++) {
			for (int j = 0; j < 15; j++) {
				chesses[i][j] = new ChessLabel(i, j, this);
				this.add(chesses[i][j]);
			}
		}
	}

    /**
     * 根据棋谱刷新棋盘（复用现有棋格，避免重复创建组件导致叠加）
     */
    public void createChessBoardByRecord() {
        if (chessCtrl == null) {
            throw new IllegalStateException("ChessBoard not initialized");
        }
        chessCtrl.closeChessEffect();
        for (int i = 0; i < 15; i++) {
            for (int j = 0; j < 15; j++) {
                chesses[i][j].reset();
            }
        }
        ChessRecord chessRecord = ChessRecord.getInstance();
        int index = 0;
        for (ChessProperties properties : chessRecord.getChessList()) {
            int x = properties.getX();
            int y = properties.getY();
            chesses[x][y].paintForRecordProperties(index++, properties);
        }
        restoreWinLine();
        if (chessRecord.getStatus() != GameConst.STATE_END && chessRecord.getLastChess() != null) {
            chessCtrl.blinkLastChess();
        }
        repaint();
    }

    /**
     * 终局棋谱恢复静态连线标记；进行中的棋局则清除标记
     */
    private void restoreWinLine() {
        ChessRecord record = ChessRecord.getInstance();
        List<Point> line = null;
        if (record.getStatus() == GameConst.STATE_END && record.getWinner() != GameConst.CHESS_NULL) {
            ChessProperties last = record.getLastChess();
            if (last != null) {
                line = ChessUtil.findWinLine(record.getCHESS(), last.getX(), last.getY(), last.getType());
            }
        }
        if (line != null) {
            WinLineAnimation.showStatic(line);
        } else {
            WinLineAnimation.cancel();
        }
    }
}
