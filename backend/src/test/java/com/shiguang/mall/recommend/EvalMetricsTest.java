package com.shiguang.mall.recommend;

import com.shiguang.mall.recommend.EvalMetrics.Metrics;
import com.shiguang.mall.recommend.EvalMetrics.UserResult;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 离线评测指标纯函数测试：Precision@K、Recall@K、NDCG@K、Coverage、Diversity。
 */
class EvalMetricsTest {
    @Test
    void precisionRecallNdcgCoverageAndDiversityForSingleUser() {
        List<UserResult> results = List.of(new UserResult(List.of(1L, 2L, 3L, 4L), Set.of(2L)));
        Map<Long, Long> cats = Map.of(1L, 10L, 2L, 11L, 3L, 10L, 4L, 12L);
        Metrics m = EvalMetrics.compute(results, 2, 8, cats);
        // Top-2 中第 2 位命中：Precision@2 = 1/2，Recall@2 = 1/1，NDCG@2 = (1/log2(3)) / 1
        assertEquals(0.5, m.precision(), 1e-9);
        assertEquals(1.0, m.recall(), 1e-9);
        assertEquals(1.0 / (Math.log(3) / Math.log(2)), m.ndcg(), 1e-9);
        // Top-2 覆盖商品 {1,2}，Candidate 集合按前 K 截断后的并集 / 候选总数 = 2/8
        assertEquals(0.25, m.coverage(), 1e-9);
        assertEquals(2.0, m.diversity(), 1e-9);
    }

    @Test
    void hitBeyondKIsIgnoredAndRankOneHasFullNdcg() {
        List<UserResult> results = List.of(
                new UserResult(List.of(5L, 6L, 7L), Set.of(7L)),
                new UserResult(List.of(8L, 9L), Set.of(8L, 9L)));
        Map<Long, Long> cats = Map.of(5L, 1L, 6L, 2L, 7L, 3L, 8L, 4L, 9L, 4L);
        Metrics m = EvalMetrics.compute(results, 2, 10, cats);
        // 用户 1：Top-2 未命中，Precision=0，NDCG=0；用户 2：两位都命中，Precision=1，Recall=1，NDCG=1
        assertEquals(0.5, m.precision(), 1e-9);
        assertEquals(0.5, m.recall(), 1e-9);
        assertEquals(0.5, m.ndcg(), 1e-9);
        // 并集只统计前 K：{5,6,8,9} = 4 / 10
        assertEquals(0.4, m.coverage(), 1e-9);
        // 用户 1 两个不同类目，用户 2 两个商品同类目 4
        assertEquals(1.5, m.diversity(), 1e-9);
    }

    @Test
    void ndcgPenalizesLowerRankMoreThanHigherRank() {
        Map<Long, Long> cats = Map.of(1L, 1L, 2L, 2L);
        Metrics first = EvalMetrics.compute(List.of(new UserResult(List.of(1L, 2L), Set.of(1L))), 2, 2, cats);
        Metrics second = EvalMetrics.compute(List.of(new UserResult(List.of(2L, 1L), Set.of(1L))), 2, 2, cats);
        assertEquals(1.0, first.ndcg(), 1e-9);
        assertEquals(1.0 / (Math.log(3) / Math.log(2)), second.ndcg(), 1e-9);
        assertEquals(first.precision(), second.precision(), 1e-9);
        assertEquals(first.recall(), second.recall(), 1e-9);
    }

    @Test
    void emptyInputsAndEmptyCandidatesAreSafe() {
        Metrics empty = EvalMetrics.compute(List.of(), 10, 0, Map.of());
        assertEquals(0.0, empty.precision());
        assertEquals(0.0, empty.ndcg());
        assertEquals(0.0, empty.coverage());
        Metrics noCandidates = EvalMetrics.compute(List.of(new UserResult(List.of(1L), Set.of(1L))), 10, 0, Map.of());
        assertEquals(0.0, noCandidates.coverage());
        assertEquals(1.0, noCandidates.recall());
        assertEquals(0.0, noCandidates.diversity());
    }
}
