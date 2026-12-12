package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通知接收人来源
 */
@Getter
@AllArgsConstructor
public enum NotifyTargetModeEnum implements CodeDesc {
    MANUAL(1, "手动填写"),
    APP_MEMBER(2, "按应用成员角色");

    private final Integer code;
    private final String desc;

    public static NotifyTargetModeEnum of(Integer code) {
        for (NotifyTargetModeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
