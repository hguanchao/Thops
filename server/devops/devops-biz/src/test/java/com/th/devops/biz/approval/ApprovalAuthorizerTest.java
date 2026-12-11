package com.th.devops.biz.approval;

import com.th.devops.api.dto.env.ApproverConfig;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApprovalAuthorizerTest {

    @Test
    void allowsConfiguredUser() {
        assertTrue(ApprovalAuthorizer.canHandle(null, configs("USER", 7L, 8L), 1, 7L, null));
    }

    @Test
    void rejectsOtherUser() {
        assertFalse(ApprovalAuthorizer.canHandle(7L, configs("USER", 7L), 1, 8L, null));
    }

    @Test
    void allowsConfiguredRole() {
        assertTrue(ApprovalAuthorizer.canHandle(null, configs("ROLE", 3L), 1, 9L, "2,3"));
    }

    @Test
    void allowsPermissionFallbackWhenNoApproverConfigured() {
        assertTrue(ApprovalAuthorizer.canHandle(null, List.of(), 1, 9L, null));
    }

    @Test
    void rejectsAnonymous() {
        assertFalse(ApprovalAuthorizer.canHandle(null, List.of(), 1, null, null));
    }

    private List<ApproverConfig> configs(String type, Long... ids) {
        ApproverConfig config = new ApproverConfig();
        config.setType(type);
        config.setIds(Arrays.asList(ids));
        return List.of(config);
    }
}
