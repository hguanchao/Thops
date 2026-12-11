package com.th.devops.biz.insight;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KbSplitterTest {

    @Test
    void splitsByParagraphAndSize() {
        String content = "第一段内容较短。\n\n第二段内容也很短。\n\n第三段。";
        List<String> chunks = KbSplitter.split(content, 12);
        assertTrue(chunks.size() >= 2);
        assertTrue(chunks.stream().allMatch(chunk -> chunk.length() <= 12));
        assertTrue(String.join("", chunks).contains("第一段"));
        assertTrue(String.join("", chunks).contains("第三段"));
    }

    @Test
    void splitsLongParagraphAtWordBoundary() {
        String content = "word ".repeat(50);
        List<String> chunks = KbSplitter.split(content, 50);
        assertTrue(chunks.size() > 1);
        assertTrue(chunks.stream().allMatch(chunk -> chunk.length() <= 50));
    }

    @Test
    void blankContentReturnsEmpty() {
        assertTrue(KbSplitter.split(null, 100).isEmpty());
        assertTrue(KbSplitter.split("  \n ", 100).isEmpty());
    }
}
