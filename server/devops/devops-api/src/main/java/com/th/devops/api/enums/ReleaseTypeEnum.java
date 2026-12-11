package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 发布类型
 */
@Getter
@AllArgsConstructor
public enum ReleaseTypeEnum implements CodeDesc {
    RELEASE(1, "发布"),
    ROLLBACK(2, "回滚");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static ReleaseTypeEnum of(Integer code) {
        for (ReleaseTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
