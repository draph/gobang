package com.efun.gobang.record;

import com.efun.gobang.constant.GameConst;
import lombok.Getter;
import lombok.Setter;
import java.io.Serializable;
import java.util.ArrayList;

/**
 * 棋局记录：运行中的棋盘、棋谱和行棋状态由 EDT 串行维护。
 * 棋谱须从黑方开始交替落子，坐标不重复，重建结果与 CHESS 一致；
 * 非终局的 chessType 与棋谱推导的下一方一致，winner 必须为空。
 * 通过 setChess / clearChess 更新棋盘时递增 revision，供异步 AI 拒绝旧结果。
 * getCHESS 返回实时数组，不得交给搜索线程直接试走。
 *
 * 存档沿用 Java 序列化的类名、字段和 serialVersionUID；旧 playerSide=0 按黑方处理。
 * 新增字段必须定义缺省值兼容，不能仅改 UID 来绕过加载校验；
 * 当前兼容边界是结构及棋谱一致性校验通过的存档，不承诺所有历史文件可读。
 * @author: efun
 * @create: 2019/8/12 18:29
 */
@Getter
public class ChessRecord implements Serializable {
	private static final long serialVersionUID = 5668272869592573803L;
	private static ChessRecord chessRecord = null;
	
	private ArrayList<ChessProperties> chessList;
	@Setter
	private int status;
	private int mode;
	@Setter
	private int chessType;
	@Setter
	private int winner = GameConst.CHESS_NULL;	// 胜者棋子颜色：CHESS_NULL 无 / CHESS_BLACK 黑 / CHESS_WHITE 白
	private int playerSide = GameConst.CHESS_BLACK; // 人机模式下玩家执棋方；旧存档缺省值 0 按黑方处理

	private int[][] CHESS;
	
	private long blackTime;     // 黑棋耗时（毫秒）
	private long whiteTime;     // 白棋耗时（毫秒）
	@Setter
	private long currentStartTime;  // 当前回合开始时间
	/** 棋盘变更代次；瞬态字段避免改变既有存档格式。 */
	private transient long revision;
	private boolean timerRunning;   // 计时器是否运行

	private ChessRecord(){
		chessList = new ArrayList<>();
		CHESS = new int[15][15];
		mode = GameConst.MODE_AI;
		status = GameConst.STATE_END;
		chessType = GameConst.CHESS_BLACK;
		resetTime();
	}

	public static ChessRecord getInstance(){
		if(null == chessRecord)
			chessRecord = new ChessRecord();
		return chessRecord;
	}

	/**
	 * 加载持久化棋局时更新当前实例的状态，而不是替换单例实例
	 * 避免已注入到其他组件的引用失效
	 */
	public static void setChessRecord(ChessRecord newChessRecord){
		if (newChessRecord == null) return;
		ChessRecord existing = getInstance();
		existing.stopTimer();
		int[][] sourceBoard = new int[15][15];
		if (newChessRecord.CHESS != null) {
			for (int i = 0; i < Math.min(newChessRecord.CHESS.length, sourceBoard.length); i++) {
				if (newChessRecord.CHESS[i] != null) {
					System.arraycopy(newChessRecord.CHESS[i], 0, sourceBoard[i], 0,
							Math.min(newChessRecord.CHESS[i].length, sourceBoard[i].length));
				}
			}
		}
		existing.chessList = newChessRecord.chessList == null
				? new ArrayList<>() : new ArrayList<>(newChessRecord.chessList);
		existing.status = newChessRecord.status;
		existing.mode = newChessRecord.mode;
		existing.chessType = newChessRecord.chessType;
		existing.winner = newChessRecord.winner;
		existing.playerSide = newChessRecord.getPlayerSide();
		existing.blackTime = newChessRecord.blackTime;
		existing.whiteTime = newChessRecord.whiteTime;
		for (int i = 0; i < existing.CHESS.length; i++) {
			java.util.Arrays.fill(existing.CHESS[i], GameConst.CHESS_NULL);
		}
		for (int i = 0; i < existing.CHESS.length; i++)
			System.arraycopy(sourceBoard[i], 0, existing.CHESS[i], 0, existing.CHESS[i].length);
		existing.revision++;
	}

    /** 保持既有序列化格式，冻结棋盘、棋谱和当前实际耗时。调用方在 EDT 上取快照。 */
    public ChessRecord snapshotForSave() {
        ChessRecord copy = new ChessRecord();
        copy.status = status;
        copy.mode = mode;
        copy.chessType = chessType;
        copy.winner = winner;
        copy.playerSide = playerSide;
        copy.blackTime = getBlackTime();
        copy.whiteTime = getWhiteTime();
        for (int x = 0; x < 15; x++) System.arraycopy(CHESS[x], 0, copy.CHESS[x], 0, 15);
        for (ChessProperties move : chessList) {
            ChessProperties value = new ChessProperties();
            value.setX(move.getX());
            value.setY(move.getY());
            value.setType(move.getType());
            copy.chessList.add(value);
        }
        return copy;
    }

    /** 拒绝无法安全重建 UI 的存档；旧版 playerSide=0 仍按黑方解释。 */
    void validateForLoad() throws java.io.IOException {
        if (mode < GameConst.MODE_AI || mode > GameConst.MODE_NETWORK
                || status < GameConst.STATE_END || status > GameConst.STATE_PAUSE
                || (chessType != GameConst.CHESS_BLACK && chessType != GameConst.CHESS_WHITE)
                || winner < GameConst.CHESS_NULL || winner > GameConst.CHESS_WHITE
                || playerSide < 0 || playerSide > GameConst.CHESS_WHITE
                || blackTime < 0 || whiteTime < 0
                || (status != GameConst.STATE_END && winner != GameConst.CHESS_NULL)
                || chessList == null || chessList.size() > 225 || CHESS == null || CHESS.length != 15) {
            throw new java.io.IOException("非法棋局状态");
        }
        int[][] rebuilt = new int[15][15];
        int side = GameConst.CHESS_BLACK;
        for (Object entry : chessList) {
            if (!(entry instanceof ChessProperties move) || move.getX() < 0 || move.getX() >= 15
                    || move.getY() < 0 || move.getY() >= 15 || move.getType() != side
                    || rebuilt[move.getX()][move.getY()] != GameConst.CHESS_NULL) {
                throw new java.io.IOException("非法棋谱");
            }
            rebuilt[move.getX()][move.getY()] = side;
            side = side == GameConst.CHESS_BLACK ? GameConst.CHESS_WHITE : GameConst.CHESS_BLACK;
        }
        if (status != GameConst.STATE_END && chessType != side) throw new java.io.IOException("行棋方与棋谱不一致");
        for (int x = 0; x < 15; x++) {
            if (CHESS[x] == null || !java.util.Arrays.equals(CHESS[x], rebuilt[x])) {
                throw new java.io.IOException("棋盘与棋谱不一致");
            }
        }
    }

	/**
	 * 获取指定位置的棋子
	 */
	public int getChess(int x, int y) {
		return CHESS[x][y];
	}

	/**
	 * 设置指定位置的棋子
	 */
	public void setChess(int x, int y, int value) {
		CHESS[x][y] = value;
		revision++;
	}

	/**
	 * 清空棋盘
	 */
	public void clearChess() {
		for (int i = 0; i < 15; i++) {
			for (int j = 0; j < 15; j++) {
				CHESS[i][j] = GameConst.CHESS_NULL;
			}
		}
		revision++;
	}

	/** 供异步 AI 校验棋盘是否仍是同一局面。 */
	public long getRevision() {
		return revision;
	}

	/**
	 * 添加一步棋
	 */
	public void addChess(ChessProperties cp){
		chessList.add(cp);
	}
	
	/**
	 * 移除最后一步棋
	 */
	public void removeChess(){
		int chessSum = getChessSum();
		if(chessSum == 0) return;
		chessList.remove(chessSum-1);
	}
	
	/**
	 * 获取最后一步棋
	 * @return 最后一步棋，空棋谱返回 null
	 */
	public ChessProperties getLastChess(){
		int chessSum = getChessSum();
		if(chessSum == 0) return null;
		return chessList.get(chessSum-1);
	}

	/**
	 * 获取总手数
	 * @return 棋谱中的落子数
	 */
	public int getChessSum(){
		return chessList.size();
	}
	
	/**
	 * 设置游戏模式
	 * @param mode 游戏模式
	 */
	public void setMode(int mode) {
		this.mode = mode;
	}
	
	/**
	 * 获取游戏模式
	 * @return 游戏模式
	 */
	public int getMode() {
		return mode;
	}

	/** 旧存档没有该字段，反序列化时为 0。 */
	public int getPlayerSide() {
		return playerSide == GameConst.CHESS_WHITE ? GameConst.CHESS_WHITE : GameConst.CHESS_BLACK;
	}

	public void setPlayerSide(int side) {
		if (side != GameConst.CHESS_BLACK && side != GameConst.CHESS_WHITE) {
			throw new IllegalArgumentException("玩家执棋方必须是黑方或白方");
		}
		playerSide = side;
	}

	public int getAiSide() {
		return getPlayerSide() == GameConst.CHESS_BLACK ? GameConst.CHESS_WHITE : GameConst.CHESS_BLACK;
	}
	
	/**
	 * 重置游戏
	 * @param resetStatus 是否重置游戏状态，true=设置为STATE_START，false=保持当前状态
	 */
	public void resetGame(boolean resetStatus) {
		clearChess();
		chessList.clear();
		if (resetStatus) status = GameConst.STATE_START;
		chessType = GameConst.CHESS_BLACK;
		winner = GameConst.CHESS_NULL;
		resetTime();
	}

	/**
	 * 重置游戏（重置状态）
	 */
	public void resetGame() {
		resetGame(true);
	}

	/**
	 * 判断是否为AI回合
	 * @return true-AI回合 false-玩家回合
	 */
	public boolean isAITurn() {
		return mode == GameConst.MODE_AI && chessType == getAiSide();
	}
	
	/**
	 * 重置时间
	 */
	public void resetTime() {
		blackTime = 0;
		whiteTime = 0;
		currentStartTime = 0;
		timerRunning = false;
	}

	/** 开始计时只记录起点，不创建线程或界面。 */
	public void startTimer() {
		if (status != GameConst.STATE_START || timerRunning) return;
		currentStartTime = System.currentTimeMillis();
		timerRunning = true;
	}

	/** 换方或暂停前结算当前方的实际耗时。 */
	public void stopTimer() {
		if (!timerRunning) return;
		long elapsed = Math.max(0, System.currentTimeMillis() - currentStartTime);
		if (chessType == GameConst.CHESS_BLACK) blackTime += elapsed;
		else whiteTime += elapsed;
		timerRunning = false;
		currentStartTime = 0;
	}

	/**
	 * 获取黑棋耗时
	 */
	public long getBlackTime() {
		if (timerRunning && chessType == GameConst.CHESS_BLACK && currentStartTime > 0) {
			return blackTime + Math.max(0, System.currentTimeMillis() - currentStartTime);
		}
		return blackTime;
	}
	
	/**
	 * 获取白棋耗时
	 */
	public long getWhiteTime() {
		if (timerRunning && chessType == GameConst.CHESS_WHITE && currentStartTime > 0) {
			return whiteTime + Math.max(0, System.currentTimeMillis() - currentStartTime);
		}
		return whiteTime;
	}
	
	/**
	 * 格式化时间显示
	 * @param millis 毫秒数
	 * @return 格式化后的时间字符串（mm:ss）
	 */
	public static String formatTime(long millis) {
		long seconds = millis / 1000;
		long minutes = seconds / 60;
		seconds = seconds % 60;
		return String.format("%02d:%02d", minutes, seconds);
	}
}
