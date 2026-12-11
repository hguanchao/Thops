package com.th.devops.biz.pipeline;

/**
 * 流水线保存后事件，用于 AFTER_COMMIT 同步 Jenkins job
 */
public record PipelineSavedEvent(Long pipelineId, Long appId) {
}
