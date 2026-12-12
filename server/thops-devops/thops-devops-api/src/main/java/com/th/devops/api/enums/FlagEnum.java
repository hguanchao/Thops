package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通用布尔标志（0=否 1=是）
 *
 * <p>用于 promoted、continueOnError 等二值字段，避免散落的 0/1 魔数。
 */
@Getter
@AllArgsConstructor
public enum FlagEnum implements CodeDesc {
    NO(0, "否"),
    YES(1, "是");

    private final Integer code;
    private final String desc;

    public static FlagEnum of(Integer code) {
        for (FlagEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
