package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 插件上下架状态
 */
@Getter
@AllArgsConstructor
public enum PluginStatusEnum {
    OFFLINE(0, "下架"),
    ONLINE(1, "上架");

    private final Integer code;
    private final String desc;

    public static boolean valid(Integer code) {
        return code != null && (code == ONLINE.code || code == OFFLINE.code);
    }
}
