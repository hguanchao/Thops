package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 代码源类型
 */
@Getter
@AllArgsConstructor
public enum RepoTypeEnum implements CodeDesc {
    GITHUB(1, "GitHub"),
    GITEE(2, "Gitee"),
    GITLAB(3, "GitLab");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static RepoTypeEnum of(Integer code) {
        for (RepoTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
