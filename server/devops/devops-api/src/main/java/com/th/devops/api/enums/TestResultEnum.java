package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 测试执行结果
 */
@Getter
@AllArgsConstructor
public enum TestResultEnum implements CodeDesc {
    PASS(1, "通过"),
    FAIL(2, "失败"),
    BLOCKED(3, "阻塞");

    private final Integer code;
    private final String desc;

    public static TestResultEnum of(Integer code) {
        for (TestResultEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
