package com.th.devops.biz.insight;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KbSplitterTest {

    @Test
    void packsWholeSentencesUpToChunkSize() {
        List<String> chunks = KbSplitter.split("甲一句。乙二句。丙三句。丁四句。", 8, 0);

        assertEquals(List.of("甲一句。乙二句。", "丙三句。丁四句。"), chunks);
        assertEquals("甲一句。乙二句。丙三句。丁四句。", String.join("", chunks));
    }

    @Test
    void overlapsWholeSentencesWithinLimit() {
        // overlap 超过块长一半时按一半（10）处理，只能放得下 3 句（9 字）
        List<String> chunks = KbSplitter.split("一句。二句。三句。四句。五句。六句。七句。八句。", 20, 1000);

        assertEquals(List.of("一句。二句。三句。四句。五句。六句。", "四句。五句。六句。七句。八句。"), chunks);
    }

    @Test
    void lastChunkAlwaysContainsNewContent() {
        List<String> chunks = KbSplitter.split("甲一句。乙二句。丙三句。丁四句。戊五句。己六句。庚七句。", 8, 4);

        assertEquals("己六句。庚七句。", chunks.get(chunks.size() - 1));
        for (int i = 1; i < chunks.size(); i++) {
            assertTrue(chunks.get(i - 1).length() > 4 && !chunks.get(i - 1).endsWith(chunks.get(i)),
                    "相邻块除重叠句外应有新内容");
        }
    }

    @Test
    void keepsLineBreaksBetweenLines() {
        List<String> chunks = KbSplitter.split("## 回滚步骤\n1. 停止流量\n\n2. 回滚镜像");

        assertEquals(List.of("## 回滚步骤\n1. 停止流量\n2. 回滚镜像"), chunks);
    }

    @Test
    void wrapsLongTextAtSpaces() {
        List<String> chunks = KbSplitter.split("The quick brown fox jumps over the lazy dog", 20, 0);

        assertEquals(List.of("The quick brown fox", "jumps over the lazy", "dog"), chunks);
    }

    @Test
    void keepsSpacesWhenWrappedPiecesShareAChunk() {
        List<String> chunks = KbSplitter.split("kubectl rollout undo deployment/app", 30, 0);

        assertEquals(List.of("kubectl rollout undo", "deployment/app"), chunks);
    }

    @Test
    void hardCutsTextWithoutSpaces() {
        String content = "无标点的超长句子".repeat(20);
        List<String> chunks = KbSplitter.split(content, 50, 0);

        assertEquals(List.of(content.substring(0, 50), content.substring(50, 100),
                content.substring(100, 150), content.substring(150)), chunks);
    }

    @Test
    void blankContentReturnsEmpty() {
        assertTrue(KbSplitter.split(null).isEmpty());
        assertTrue(KbSplitter.split("  \n ").isEmpty());
    }
}
