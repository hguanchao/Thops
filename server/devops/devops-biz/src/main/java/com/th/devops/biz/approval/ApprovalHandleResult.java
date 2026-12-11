package com.th.devops.biz.approval;

/**
 * 审批处理结果
 *
 * @param success 是否推进了状态
 * @param message 提示
 */
public record ApprovalHandleResult(boolean success, String message) {
}
