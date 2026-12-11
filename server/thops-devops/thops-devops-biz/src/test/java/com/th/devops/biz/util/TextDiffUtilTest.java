package com.th.devops.biz.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextDiffUtilTest {

    @Test
    void unchangedLinesKeepPrefix() {
        List<String> diff = TextDiffUtil.diff("a\nb", "a\nb");
        assertEquals(List.of("  a", "  b"), diff);
    }

    @Test
    void changedLineProducesAddAndRemove() {
        List<String> diff = TextDiffUtil.diff("a\nb", "a\nc");
        assertTrue(diff.contains("- b"));
        assertTrue(diff.contains("+ c"));
    }
}
