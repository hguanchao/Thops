package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 阶段执行体
 */
@Getter
@AllArgsConstructor
public enum ExecutorTypeEnum implements CodeDesc {
    JENKINS(1, "Jenkins"),
    PLATFORM(2, "平台");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static ExecutorTypeEnum of(Integer code) {
        for (ExecutorTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
