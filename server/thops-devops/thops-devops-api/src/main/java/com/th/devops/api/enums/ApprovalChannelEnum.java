package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 审批处理渠道
 */
@Getter
@AllArgsConstructor
public enum ApprovalChannelEnum implements CodeDesc {
    PLATFORM(0, "平台"),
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
    public static ApprovalChannelEnum of(Integer code) {
        for (ApprovalChannelEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 按渠道名取枚举
     *
     * @param name wecom / dingtalk
     * @return 枚举，未命中返回 null
     */
    public static ApprovalChannelEnum ofName(String name) {
        if (name == null) {
            return null;
        }
        return switch (name.toLowerCase()) {
            case "wecom", "wechat" -> WECOM;
            case "dingtalk", "ding" -> DINGTALK;
            case "platform" -> PLATFORM;
            default -> null;
        };
    }
}
