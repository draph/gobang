package com.efun.gobang.util;

import com.efun.gobang.constant.GameConst;
import java.awt.Point;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ChessUtil {
	
	/** 判胜方向：竖、横、左上到右下、左下到右上 */
	private static final int[][] WIN_DIRECTIONS = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};
	/** 获胜所需连子数 */
	private static final int WIN_COUNT = 5;
	
	/**
	 * 将棋盘下标转换为显示坐标，例如 (0,0) 转为 A,15。
	 * @param x 行下标，从上到下为 0..14
	 * @param y 列下标，从左到右为 0..14
	 * @return 字母列和数字行，以逗号分隔
	 */
	 public static String coordinateConvert(int x, int y){
		return GameConst.CHESS_POS_X[y]+","+(15-x);  
	 }
	 
	/**
	 * 将显示坐标转换为棋盘下标。
	 * @param coordinate 字母列和数字行，以逗号分隔，例如 A,15
	 * @return 行下标、列下标
	 */
	 public static int[] coordinateConvert(String coordinate){
		 String[] s = coordinate.split(",");
		 int[] xy = new int[2];
		 xy[1] = Arrays.binarySearch(GameConst.CHESS_POS_X, s[0]);
		 xy[0] = 15 - Integer.parseInt(s[1]);
		 return xy;
	 }

	/**
	 * 查找经过 (x,y) 的整段同色连线（含长连，供终局高亮使用）
	 * @param board 棋盘快照，board[x][y]
	 * @param chessType 棋子颜色
	 * @return 沿线有序坐标，未连成 5 子返回 null
	 */
	public static List<Point> findWinLine(int[][] board, int x, int y, int chessType) {
		if (board == null || chessType == GameConst.CHESS_NULL
				|| x < 0 || x >= board.length || y < 0 || y >= board[x].length
				|| board[x][y] != chessType) {
			return null;
		}
		for (int[] dir : WIN_DIRECTIONS) {
			List<Point> line = collectLine(board, x, y, chessType, dir[0], dir[1]);
			if (line.size() >= WIN_COUNT) {
				return line;
			}
		}
		return null;
	}

	/** 沿给定方向收集整段连续同色棋子，按方向有序返回 */
	private static List<Point> collectLine(int[][] board, int x, int y, int chessType, int dx, int dy) {
		int startX = x;
		int startY = y;
		while (isSameColor(board, startX - dx, startY - dy, chessType)) {
			startX -= dx;
			startY -= dy;
		}
		List<Point> line = new ArrayList<>();
		int cx = startX;
		int cy = startY;
		while (isSameColor(board, cx, cy, chessType)) {
			line.add(new Point(cx, cy));
			cx += dx;
			cy += dy;
		}
		return line;
	}

	private static boolean isSameColor(int[][] board, int x, int y, int chessType) {
		return x >= 0 && x < board.length && y >= 0 && y < board[x].length && board[x][y] == chessType;
	}
	
}
