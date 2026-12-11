package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 插件范围
 */
@Getter
@AllArgsConstructor
public enum PluginScopeEnum {
    OFFICIAL("OFFICIAL", "官方"),
    THIRD_PARTY("THIRD_PARTY", "三方");

    private final String code;
    private final String desc;

    public static boolean valid(String code) {
        for (PluginScopeEnum item : values()) {
            if (item.code.equalsIgnoreCase(code)) {
                return true;
            }
        }
        return false;
    }
}
