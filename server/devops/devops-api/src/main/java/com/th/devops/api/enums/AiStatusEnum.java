package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * AI 归因状态
 */
@Getter
@AllArgsConstructor
public enum AiStatusEnum implements CodeDesc {
    PENDING(0, "待分析"),
    SUCCESS(1, "已完成"),
    SKIPPED(2, "已跳过"),
    FAILED(3, "失败");

    private final Integer code;
    private final String desc;
}
