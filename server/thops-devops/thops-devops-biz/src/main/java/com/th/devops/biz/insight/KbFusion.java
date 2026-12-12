package com.th.devops.biz.insight;

import lombok.Data;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 知识库混合检索融合器。
 *
 * <p>向量检索擅长语义相似（"部署异常" 命中 "发布失败"），
 * 全文检索擅长精确匹配（错误码、专有名词、编号）。两路召回各有盲区，
 * 因此用 RRF（Reciprocal Rank Fusion）按名次融合：
 * score = Σ 1/(k + rank)，k 取 60 为业界常用值。
 *
 * <p>同一 chunk 被两路同时命中时得分叠加，排名自然靠前；
 * 只被一路命中的 chunk 也有机会进入结果，兼顾召回与精度。
 */
public final class KbFusion {

    /** RRF 平滑常数，抑制头部名次的过度优势 */
    private static final double RRF_K = 60.0;

    private KbFusion() {
    }

    /**
     * 融合两路召回结果。
     *
     * @param vectorHits  向量检索命中（已按相似度降序）
     * @param keywordHits 全文检索命中（已按 ts_rank 降序）
     * @param topK        最终返回条数
     * @return 融合后的命中列表，按 RRF 得分降序
     */
    public static List<Candidate> fuse(List<Candidate> vectorHits, List<Candidate> keywordHits, int topK) {
        Map<Long, Candidate> merged = new LinkedHashMap<>();
        accumulate(merged, vectorHits);
        accumulate(merged, keywordHits);
        List<Candidate> result = new ArrayList<>(merged.values());
        result.sort(Comparator.comparingDouble(Candidate::getScore).reversed());
        return result.size() <= topK ? result : new ArrayList<>(result.subList(0, topK));
    }

    private static void accumulate(Map<Long, Candidate> merged, List<Candidate> hits) {
        for (int i = 0; i < hits.size(); i++) {
            Candidate hit = hits.get(i);
            Candidate existing = merged.get(hit.getChunkId());
            double contribution = 1.0 / (RRF_K + i + 1);
            if (existing == null) {
                hit.setScore(contribution);
                merged.put(hit.getChunkId(), hit);
            } else {
                existing.setScore(existing.getScore() + contribution);
            }
        }
    }

    /**
     * 候选片段，两路结果按切块 id 合并
     */
    @Data
    public static class Candidate {
        private Long chunkId;
        private Long documentId;
        private Integer chunkIndex;
        private String content;
        private String title;
        private double score;

        public Candidate(Long chunkId, Long documentId, Integer chunkIndex, String content, String title) {
            this.chunkId = chunkId;
            this.documentId = documentId;
            this.chunkIndex = chunkIndex;
            this.content = content;
            this.title = title;
        }
    }
}
