package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通知记录状态
 */
@Getter
@AllArgsConstructor
public enum NotifyStatusEnum implements CodeDesc {
    PENDING(0, "待发送"),
    SUCCESS(1, "成功"),
    FAILED(2, "失败");

    private final Integer code;
    private final String desc;
}
