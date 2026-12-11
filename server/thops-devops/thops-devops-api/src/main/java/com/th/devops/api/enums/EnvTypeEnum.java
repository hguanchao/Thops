package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 环境类型
 */
@Getter
@AllArgsConstructor
public enum EnvTypeEnum implements CodeDesc {
    DEV(1, "开发"),
    STAGING(2, "预发"),
    PROD(3, "生产");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static EnvTypeEnum of(Integer code) {
        for (EnvTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
