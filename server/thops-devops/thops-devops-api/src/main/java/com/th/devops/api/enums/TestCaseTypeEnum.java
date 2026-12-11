package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 测试用例类型
 */
@Getter
@AllArgsConstructor
public enum TestCaseTypeEnum implements CodeDesc {
    FUNCTIONAL(1, "功能"),
    API(2, "接口"),
    PERFORMANCE(3, "性能");

    private final Integer code;
    private final String desc;

    public static TestCaseTypeEnum of(Integer code) {
        for (TestCaseTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
