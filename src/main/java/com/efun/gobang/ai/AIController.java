package com.efun.gobang.ai;

import com.efun.gobang.ui.dialog.AppDialogs;
import com.efun.gobang.constant.GameConst;
import com.efun.gobang.control.ChessCtrl;
import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.record.ChessRecord;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/** 管理 AI 搜索任务的生命周期；实时棋局只在 EDT 上读取和提交。 */
public class AIController {
    private static final Logger LOG = Logger.getLogger(AIController.class.getName());
    private final ChessRecord chessRecord;
    private final ChessCtrl chessCtrl;
    private final ExecutorService executor;
    private final GameAI gameAI;
    private volatile boolean isThinking;
    private long taskSequence;
    private Task currentTask;

    private static final class Token implements java.util.function.BooleanSupplier {
        private final AtomicBoolean cancelled = new AtomicBoolean();
        @Override public boolean getAsBoolean() { return cancelled.get() || Thread.currentThread().isInterrupted(); }
        void cancel() { cancelled.set(true); }
    }
    private static final class Task {
        final long id; final SearchRequest request; final Token token; final long startMillis;
        Future<?> future; Timer delayTimer;
        Task(long id, SearchRequest request, Token token) {
            this.id = id; this.request = request; this.token = token; this.startMillis = System.currentTimeMillis();
        }
    }

    public AIController(ChessRecord record, ChessCtrl ctrl) {
        this(record, ctrl, newSearchExecutor(), new GameAI());
    }

    /** 供包内测试注入执行器和搜索引擎；调用方须提供串行执行搜索任务的执行器。 */
    AIController(ChessRecord record, ChessCtrl ctrl, ExecutorService executor, GameAI gameAI) {
        this.chessRecord = record; this.chessCtrl = ctrl;
        this.executor = executor == null ? newSearchExecutor() : executor;
        this.gameAI = gameAI == null ? new GameAI() : gameAI;
    }

    private static ExecutorService newSearchExecutor() {
        ThreadFactory factory = r -> { Thread t = new Thread(r, "gobang-ai-search"); t.setDaemon(true); return t; };
        return Executors.newSingleThreadExecutor(factory);
    }

    public boolean isThinking() { return isThinking; }
    long currentTaskId() { return taskSequence; }

    public void newGame() { runOnEdt(this::invalidateOnEdt); }
    public void pause() { runOnEdt(this::invalidateOnEdt); }
    public void shutdown() { runOnEdt(() -> { invalidateOnEdt(); executor.shutdownNow(); }); }

    public void makeMove() {
        if (!SwingUtilities.isEventDispatchThread()) { SwingUtilities.invokeLater(this::makeMove); return; }
        if (currentTask != null || isThinking || chessRecord.getStatus() != GameConst.STATE_START
                || !chessRecord.isAITurn()) return;
        Difficulty difficulty = Difficulty.fromId(GlobalParams.difficulty);
        SearchRequest request = new SearchRequest(chessRecord.getCHESS(), chessRecord.getRevision(),
                chessRecord.getChessType(), difficulty, GlobalParams.ban, chessRecord.getMode());
        Task task = new Task(++taskSequence, request, new Token());
        currentTask = task; isThinking = true; updateButtonsOnEdt();
        try { task.future = executor.submit(() -> runSearch(task)); }
        catch (RuntimeException e) {
            LOG.log(Level.WARNING, "提交 AI 搜索失败", e);
            completeOnEdt(task, recover(request, e));
        }
    }

    private void runSearch(Task task) {
        SearchResult result;
        try {
            if (task.token.getAsBoolean()) { completeOnEdt(task, SearchResult.cancelled()); return; }
            result = gameAI.search(task.request, task.token);
        } catch (CancellationException e) {
            Thread.currentThread().interrupt(); result = SearchResult.cancelled();
        } catch (Exception e) {
            LOG.log(Level.WARNING, "AI 搜索异常，使用快照上的安全落子", e);
            result = recover(task.request, e);
        }
        if (task.token.getAsBoolean()) result = SearchResult.cancelled();
        completeOnEdt(task, result);
    }

    private void completeOnEdt(Task task, SearchResult result) {
        if (SwingUtilities.isEventDispatchThread()) scheduleOrCommitOnEdt(task, result);
        else SwingUtilities.invokeLater(() -> scheduleOrCommitOnEdt(task, result));
    }

    private void scheduleOrCommitOnEdt(Task task, SearchResult result) {
        if (!isCurrent(task)) return;
        int delay = Math.max(0, task.request.getDifficulty().thinkDelayMs
                - (int) Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - task.startMillis));
        if (delay > 0) {
            task.delayTimer = new Timer(delay, e -> commitOnEdt(task, result));
            task.delayTimer.setRepeats(false); task.delayTimer.start();
        } else commitOnEdt(task, result);
    }

    private void commitOnEdt(Task task, SearchResult result) {
        if (!isCurrent(task)) return;
        if (result.isCancelled()) { finishOnEdt(task); return; }
        if (!snapshotStillCurrent(task.request)) {
            finishOnEdt(task);
            if (chessRecord.getStatus() == GameConst.STATE_START && chessRecord.isAITurn()) makeMove();
            return;
        }
        try {
        int move = result.getMove();
        if (move < 0) {
            // 搜索可能因预算/实现异常返回空结果；只有确认快照上确实没有合法手才判终局。
            move = findLegalMove(task.request);
            if (move < 0) {
                finishNoMoveOnEdt(task);
                return;
            }
        }
        int x = Board.xOf(move), y = Board.yOf(move);
        if (!isLegal(task.request, x, y)) {
            move = findLegalMove(task.request);
            if (move < 0) { finishNoMoveOnEdt(task); return; }
            x = Board.xOf(move); y = Board.yOf(move);
        }
        chessCtrl.chess(x, y);
        }
        catch (Exception e) {
            LOG.log(Level.WARNING, "AI 落子失败，暂停对局", e);
            pauseUnrecoverableOnEdt(task);
            return;
        }
        finally { finishOnEdt(task); }
    }

    private boolean snapshotStillCurrent(SearchRequest request) {
        if (chessRecord.getStatus() != GameConst.STATE_START || chessRecord.getMode() != request.getMode()
                || !chessRecord.isAITurn() || chessRecord.getChessType() != request.getSide()
                || chessRecord.getRevision() != request.getRevision() || GlobalParams.ban != request.isBanEnabled()
                || Difficulty.fromId(GlobalParams.difficulty) != request.getDifficulty()) return false;
        int[][] live = chessRecord.getCHESS(), snapshot = request.getBoard();
        for (int x = 0; x < 15; x++) for (int y = 0; y < 15; y++) if (live[x][y] != snapshot[x][y]) return false;
        return true;
    }

    private boolean isLegal(SearchRequest request, int x, int y) {
        return x >= 0 && x < 15 && y >= 0 && y < 15
                && PatternAnalyzer.isLegalMove(toCells(request.getBoard()), x, y,
                request.getSide(), request.isBanEnabled());
    }

    private int findLegalMove(SearchRequest request) {
            byte[] cells = toCells(request.getBoard());
            for (int x = 0; x < 15; x++) for (int y = 0; y < 15; y++)
                if (PatternAnalyzer.isLegalMove(cells, x, y, request.getSide(), request.isBanEnabled())) return Board.index(x, y);
        return -1;
    }

    private SearchResult recover(SearchRequest request, Exception failure) {
        try {
            return SearchResult.fallback(findLegalMove(request), failure);
        } catch (CancellationException e) {
            return SearchResult.cancelled();
        } catch (Exception e) {
            failure.addSuppressed(e);
            return SearchResult.fallback(-1, failure);
        }
    }

    private static byte[] toCells(int[][] board) {
        byte[] cells = new byte[225];
        for (int x = 0; x < 15; x++) for (int y = 0; y < 15; y++) cells[x * 15 + y] = (byte) board[x][y];
        return cells;
    }

    private void finishNoMoveOnEdt(Task task) {
        if (!isCurrent(task)) return;
        chessCtrl.finishWithoutWinLine(task.request.isFull() ? GameConst.CHESS_NULL
                : (task.request.getSide() == GameConst.CHESS_BLACK ? GameConst.CHESS_WHITE : GameConst.CHESS_BLACK));
        finishOnEdt(task);
    }

    private void pauseUnrecoverableOnEdt(Task task) {
        if (!isCurrent(task)) return;
        chessCtrl.pause();
        try {
            AppDialogs.message(com.efun.gobang.ui.factory.ComponentFactory.getGobang(), "AI 提示", "AI 暂时无法落子，对局已暂停。", AppDialogs.Kind.WARNING);
        } catch (Exception ignored) {
            // 无图形环境的测试/启动阶段只保留暂停状态与日志。
        }
        finishOnEdt(task);
    }

    private boolean isCurrent(Task task) { return currentTask == task && task.id == taskSequence; }
    private void finishOnEdt(Task task) {
        if (!isCurrent(task)) return;
        if (task.delayTimer != null) { task.delayTimer.stop(); task.delayTimer = null; }
        currentTask = null; isThinking = false; updateButtonsOnEdt();
    }
    private void invalidateOnEdt() {
        taskSequence++; Task task = currentTask; currentTask = null; isThinking = false;
        if (task != null) {
            task.token.cancel(); if (task.delayTimer != null) task.delayTimer.stop();
            if (task.future != null) task.future.cancel(true);
        }
        updateButtonsOnEdt();
    }
    private void updateButtonsOnEdt() { chessCtrl.updateControlButton(); }
    private static void runOnEdt(Runnable r) {
        if (SwingUtilities.isEventDispatchThread()) { r.run(); return; }
        try { SwingUtilities.invokeAndWait(r); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        catch (java.lang.reflect.InvocationTargetException e) { throw new RuntimeException(e.getCause()); }
    }
}
