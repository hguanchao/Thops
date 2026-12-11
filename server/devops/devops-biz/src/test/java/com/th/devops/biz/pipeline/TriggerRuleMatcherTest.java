package com.th.devops.biz.pipeline;

import com.th.devops.biz.git.WebhookEvent;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TriggerRuleMatcherTest {

    private final TriggerRuleMatcher matcher = new TriggerRuleMatcher();

    @Test
    void detectsPathFilter() {
        assertTrue(matcher.hasPathFilter("[{\"eventType\":2,\"pathFilter\":\"src/**\"}]"));
        assertFalse(matcher.hasPathFilter("[{\"eventType\":2}]"));
    }

    @Test
    void matchesMrChangedPath() {
        WebhookEvent event = event(2, "main", List.of("src/main/A.java"));
        assertTrue(matcher.matches("[{\"eventType\":2,\"branchPattern\":\"main\",\"pathFilter\":\"src/**\"}]", event));
    }

    @Test
    void rejectsMrOtherPath() {
        WebhookEvent event = event(2, "main", List.of("docs/readme.md"));
        assertFalse(matcher.matches("[{\"eventType\":2,\"branchPattern\":\"main\",\"pathFilter\":\"src/**\"}]", event));
    }

    @Test
    void emptyChangedPathsKeepsFailOpen() {
        WebhookEvent event = event(4, "v1.0.0", List.of());
        assertTrue(matcher.matches("[{\"eventType\":4,\"branchPattern\":\"v*\",\"pathFilter\":\"src/**\"}]", event));
    }

    private WebhookEvent event(Integer triggerType, String branch, List<String> paths) {
        WebhookEvent event = new WebhookEvent();
        event.setTriggerType(triggerType);
        event.setBranch(branch);
        event.setChangedPaths(paths);
        return event;
    }
}
