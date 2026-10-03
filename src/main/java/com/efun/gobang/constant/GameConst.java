package com.efun.gobang.constant;

/**
 * 棋盘、对局和棋子常量，也包含棋格及坐标区域的显示尺寸。
 */
public final class GameConst {

    private GameConst() {}

    /** 棋盘坐标方向 */
    public final static int CHESSBOARD_MARK_NORTH = 0;
    public final static int CHESSBOARD_MARK_SOUTH = 1;
    public final static int CHESSBOARD_MARK_WEST = 2;
    public final static int CHESSBOARD_MARK_EAST = 3;

    /** 棋盘坐标尺寸 */
    public final static int CHESSBOARD_MARK_SIZE = 20;
    /** 棋盘每一格尺寸 */
    public final static int CHESS_SIZE = 35;
    /** 棋盘下棋区域宽高 */
    public static final int CHESSBOARD_SIZE = CHESS_SIZE * 15;
    /** 棋盘完整宽高（含坐标） */
    public static final int CHESSBOARD_FULL_SIZE = CHESSBOARD_SIZE + CHESSBOARD_MARK_SIZE * 2;

    /** 坐标数组 X（字母列） */
    public static final String[] CHESS_POS_X = {"A","B","C","D","E","F","G","H","I","J","K","L","M","N","O"};
    /** 坐标数组 Y（数字行） */
    public static final String[] CHESS_POS_Y = {"1","2","3","4","5","6","7","8","9","10","11","12","13","14","15"};

    /** 己方 / 对方 */
    public final static int OWN = 0;
    public final static int OPPONENT = 1;

    /** 棋子类型 */
    public final static int CHESS_NULL = 0;
    public final static int CHESS_BLACK = 1;
    public final static int CHESS_WHITE = 2;

    /** 模式 */
    public final static int MODE_AI = 1;
    public final static int MODE_PERSONAL = 2;
    public final static int MODE_NETWORK = 3;

    /** 棋局状态 */
    public final static int STATE_START = 1;
    public final static int STATE_PAUSE = 2;
    public final static int STATE_END = 0;
    
    /** 游戏结果 */
    public final static int RESULT_NONE = 0;
    public final static int RESULT_PLAYER_WIN = 1;
    public final static int RESULT_AI_WIN = 2;
}
