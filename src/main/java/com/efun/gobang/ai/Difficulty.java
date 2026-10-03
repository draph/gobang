package com.efun.gobang.ai;

/**
 * 难度分级。规则与直接战术对所有档位一致，棋力由搜索预算和布局感知区分。
 * <ul>
 *   <li>搜索：深度、候选数；</li>
 *   <li>威胁搜索：VCF 深度；</li>
 *   <li>规则：禁手开启时，所有档位使用相同的黑方禁手判定；</li>
 *   <li>评估：感知度随盘面复杂度降低，影响部分棋形分值和叉杀排序加分；
 *       四、五和长连不衰减，直线活三仅在新手档衰减；</li>
 *   <li>选择：按排序和搜索结果选点；白方回应天元首手时随机选择邻近空点。</li>
 * </ul>
 */
public enum Difficulty {
    //             id  name   depth cand nodes      think time  vcf clarityFloor decayLiveThree
    BEGINNER     (0, "新手",  2,    8,      5_000,  250,  250,   0,  45, true),
    AMATEUR      (1, "业余",  5,   12,     30_000,  450, 1000,   2,  75, false),
    PROFESSIONAL (2, "职业",  9,   16,     90_000,  900, 3000,   8,  90, false),
    MASTER       (3, "大师", 13,   20,    180_000, 1400, 6000,  12, 100, false);

    public final int id;
    public final String name;
    /** 迭代加深的最大深度。 */
    public final int maxDepth;
    /** negamax 普通分支的候选数上限；根节点、强制分支和其他搜索不使用此上限。 */
    public final int candidateCount;
    /** 单次搜索的结点预算，在搜索停止检查时判断是否达到。 */
    public final long nodeBudget;
    /** 从提交任务到允许落子的最短等待时间（毫秒）；搜索提前完成时延迟提交结果。 */
    public final int thinkDelayMs;
    /** 单步搜索的软时间预算（毫秒）；迭代加深超时返回最近完成的深度结果，或预选合法手。 */
    public final int timeBudgetMs;
    /** 威胁搜索（VCF）的最大深度；0=完全不跑威胁搜索。 */
    public final int vcfPly;
    /** 复杂局面中的感知下限。 */
    public final int clarityFloor;
    /** 是否让直线活三的分值随感知度线性衰减。 */
    public final boolean decayLiveThree;

    Difficulty(int id, String name, int maxDepth, int candidateCount, long nodeBudget,
               int thinkDelayMs, int timeBudgetMs, int vcfPly,
               int clarityFloor, boolean decayLiveThree) {
        this.id = id;
        this.name = name;
        this.maxDepth = maxDepth;
        this.candidateCount = candidateCount;
        this.nodeBudget = nodeBudget;
        this.thinkDelayMs = thinkDelayMs;
        this.timeBudgetMs = timeBudgetMs;
        this.vcfPly = vcfPly;
        this.clarityFloor = clarityFloor;
        this.decayLiveThree = decayLiveThree;
    }

    /** complexity 为 0..1，按局面本身计算，一次搜索中保持不变。 */
    public int clarityForComplexity(double complexity) {
        double c = Math.max(0, Math.min(1, complexity));
        return (int) Math.round(100 - (100 - clarityFloor) * c);
    }

    public static Difficulty fromId(int id) {
        for (Difficulty d : values()) {
            if (d.id == id) return d;
        }
        return AMATEUR;
    }
}
