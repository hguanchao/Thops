package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 应用状态
 */
@Getter
@AllArgsConstructor
public enum AppStatusEnum implements CodeDesc {
    DISABLED(0, "停用"),
    ENABLED(1, "启用"),
    ARCHIVED(2, "归档");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static AppStatusEnum of(Integer code) {
        for (AppStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
