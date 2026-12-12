package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通知发送方式
 */
@Getter
@AllArgsConstructor
public enum NotifySendModeEnum implements CodeDesc {
    ROBOT(1, "群机器人"),
    APP(2, "应用消息/工作通知");

    private final Integer code;
    private final String desc;

    public static NotifySendModeEnum of(Integer code) {
        for (NotifySendModeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
