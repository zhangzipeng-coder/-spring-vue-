package com.shiguang.mall.recommend;

import java.util.*;

/**
 * 离线评测指标纯函数（4.7.2）。
 */
public final class EvalMetrics {
    private EvalMetrics() {}

    public record UserResult(List<Long> recommended, Set<Long> truth) {}
    public record Metrics(double precision, double recall, double ndcg, double coverage, double diversity) {}

    public static Metrics compute(List<UserResult> results, int k, int candidateCount, Map<Long, Long> itemCategories) {
        if (results.isEmpty()) return new Metrics(0, 0, 0, 0, 0);
        double precisionSum = 0, recallSum = 0, ndcgSum = 0, diversitySum = 0;
        Set<Long> union = new HashSet<>();
        for (UserResult ur : results) {
            List<Long> recs = ur.recommended().size() > k ? ur.recommended().subList(0, k) : ur.recommended();
            int hits = 0;
            double dcg = 0;
            Set<Long> cats = new HashSet<>();
            for (int i = 0; i < recs.size(); i++) {
                long pid = recs.get(i);
                union.add(pid);
                if (itemCategories.containsKey(pid)) cats.add(itemCategories.get(pid));
                if (ur.truth().contains(pid)) {
                    hits++;
                    dcg += 1.0 / (Math.log(i + 2) / Math.log(2));
                }
            }
            int denomK = Math.max(1, k);
            precisionSum += (double) hits / denomK;
            recallSum += ur.truth().isEmpty() ? 0 : (double) hits / ur.truth().size();
            double idcg = 0;
            for (int i = 0; i < Math.min(ur.truth().size(), k); i++) idcg += 1.0 / (Math.log(i + 2) / Math.log(2));
            ndcgSum += idcg > 0 ? dcg / idcg : 0;
            diversitySum += cats.size();
        }
        int n = results.size();
        double coverage = candidateCount > 0 ? (double) union.size() / candidateCount : 0;
        return new Metrics(precisionSum / n, recallSum / n, ndcgSum / n, coverage, diversitySum / n);
    }
}
