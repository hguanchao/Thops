package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 预检审查状态
 */
@Getter
@AllArgsConstructor
public enum PrecheckStatusEnum implements CodeDesc {
    PASS(1, "通过"),
    FAIL(2, "不通过"),
    ERROR(3, "异常");

    private final Integer code;
    private final String desc;

    public static PrecheckStatusEnum of(Integer code) {
        for (PrecheckStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
