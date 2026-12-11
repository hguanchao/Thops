package com.th.devops.biz.approval;

import com.th.devops.api.enums.ApprovalStatusEnum;

/**
 * 审批终态事件
 */
public record ApprovalResolvedEvent(Long approvalId, Long releaseId, Long runId, String stageKey,
                                    Integer type, Integer metric, ApprovalStatusEnum status,
                                    Long handleUser, String comment) {
}
