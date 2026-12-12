package com.th.devops.biz.insight;

import com.th.devops.biz.insight.KbFusion.Candidate;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KbFusionTest {

    @Test
    void twoRoutesBoostSharedCandidate() {
        List<Candidate> fused = KbFusion.fuse(
                List.of(candidate(1L), candidate(2L)),
                List.of(candidate(1L), candidate(3L)), 10);

        assertEquals(3, fused.size(), "两路的同一 chunk 应合并为一条");
        assertEquals(1L, fused.get(0).getChunkId(), "两路都命中的 chunk 应排最前");
        assertTrue(fused.get(0).getScore() > fused.get(1).getScore());
    }

    @Test
    void respectsTopK() {
        List<Candidate> many = IntStream.range(0, 10).mapToObj(i -> candidate((long) i)).toList();
        assertEquals(3, KbFusion.fuse(many, List.of(), 3).size());
    }

    @Test
    void returnsEmptyWhenBothRoutesEmpty() {
        assertTrue(KbFusion.fuse(List.of(), List.of(), 5).isEmpty());
    }

    private Candidate candidate(Long chunkId) {
        return new Candidate(chunkId, 1L, 0, "内容" + chunkId, "文档");
    }
}
