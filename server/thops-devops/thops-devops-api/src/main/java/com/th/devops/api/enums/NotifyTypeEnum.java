package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通知渠道类型
 */
@Getter
@AllArgsConstructor
public enum NotifyTypeEnum implements CodeDesc {
    WECOM(1, "企业微信"),
    DINGTALK(2, "钉钉");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static NotifyTypeEnum of(Integer code) {
        for (NotifyTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
