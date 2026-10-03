package com.efun.gobang.ai;

import com.efun.gobang.control.ChessCtrl;

import java.util.function.BooleanSupplier;

/**
 * AI 对外入口。搜索实现见 {@link SearchEngine} / {@link Evaluator} /
 * {@link PatternAnalyzer}，本类负责将不可变请求交给搜索引擎。
 *
 * <p>搜索全程在私有 {@link Board} 上进行，不修改 {@link ChessRecord}；
 * 选中的落子由 {@code AIController} 经 {@link ChessCtrl#chess(int, int)} 落到真实棋盘。</p>
 */
public class GameAI {

    private final SearchEngine engine;

    public GameAI() {
        this(new SearchEngine());
    }

    /** 每个控制器的唯一搜索线程拥有一个引擎。 */
    GameAI(SearchEngine engine) {
        this.engine = java.util.Objects.requireNonNull(engine);
    }

    /** 在不可变请求上执行一次搜索。 */
    public SearchResult search(SearchRequest request, BooleanSupplier cancelled) {
        int mv = engine.search(request.boardCopy(), request.getSide(), request.getDifficulty(),
                request.isBanEnabled(), cancelled == null ? () -> false : cancelled,
                request.getDifficulty().nodeBudget, request.getDifficulty().timeBudgetMs);
        if (mv < 0) return SearchResult.noMove(engine);
        return SearchResult.found(mv, engine);
    }

}
