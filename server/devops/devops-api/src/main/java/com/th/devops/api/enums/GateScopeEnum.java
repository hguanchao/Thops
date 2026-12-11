package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 门禁范围
 */
@Getter
@AllArgsConstructor
public enum GateScopeEnum implements CodeDesc {
    STAGE(1, "构建期"),
    RELEASE(2, "发布期");

    private final Integer code;
    private final String desc;
}
