package com.th.devops.biz.pipeline;

/**
 * 运行结束事件，供 AI 归因与统计使用
 */
public record RunFinishedEvent(Long runId, boolean success) {
}
