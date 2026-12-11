package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 应用成员角色
 */
@Getter
@AllArgsConstructor
public enum MemberRoleEnum {
    OWNER("OWNER", "负责人"),
    DEV("DEV", "开发"),
    RELEASE("RELEASE", "发布经理");

    private final String code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static MemberRoleEnum of(String code) {
        for (MemberRoleEnum item : values()) {
            if (item.code.equalsIgnoreCase(code)) {
                return item;
            }
        }
        return null;
    }
}
