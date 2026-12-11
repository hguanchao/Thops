package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 触发方式
 */
@Getter
@AllArgsConstructor
public enum TriggerTypeEnum implements CodeDesc {
    PUSH(1, "Push"),
    MR(2, "Merge Request"),
    MANUAL(3, "手动"),
    TAG(4, "Tag");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static TriggerTypeEnum of(Integer code) {
        for (TriggerTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
