package com.efun.gobang.ai;

/** 搜索任务结果，与实时棋局解耦。 */
public final class SearchResult {
    private final int move;
    private final boolean cancelled;
    private final boolean fallback;
    private final Throwable failure;
    private final int depth;
    private final long nodes;
    private final String stopReason;
    private final int clarity;

    private SearchResult(int move, boolean cancelled, boolean fallback, Throwable failure,
                         int depth, long nodes, String stopReason, int clarity) {
        this.move = move;
        this.cancelled = cancelled;
        this.fallback = fallback;
        this.failure = failure;
        this.depth = depth;
        this.nodes = nodes;
        this.stopReason = stopReason;
        this.clarity = clarity;
    }

    public static SearchResult found(int move, SearchEngine engine) {
        return new SearchResult(move, false, false, null, engine.getLastDepth(), engine.getNodes(),
                engine.getStopReason(), engine.getClarity());
    }

    public static SearchResult noMove(SearchEngine engine) {
        return new SearchResult(-1, false, false, null, engine.getLastDepth(), engine.getNodes(),
                engine.getStopReason(), engine.getClarity());
    }

    public static SearchResult cancelled() {
        return new SearchResult(-1, true, false, null, 0, 0, "cancelled", 0);
    }

    public static SearchResult fallback(int move, Throwable failure) {
        return new SearchResult(move, false, true, failure, 0, 0, "exception", 0);
    }

    public int getMove() { return move; }
    public int getX() { return move < 0 ? -1 : Board.xOf(move); }
    public int getY() { return move < 0 ? -1 : Board.yOf(move); }
    public boolean hasMove() { return move >= 0; }
    public boolean isCancelled() { return cancelled; }
    public boolean isFallback() { return fallback; }
    public Throwable getFailure() { return failure; }
    public boolean isFailure() { return failure != null; }
    public int getDepth() { return depth; }
    public long getNodes() { return nodes; }
    public String getStopReason() { return stopReason; }
    public int getClarity() { return clarity; }
}
