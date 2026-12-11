package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 构建类型
 */
@Getter
@AllArgsConstructor
public enum BuildTypeEnum implements CodeDesc {
    MAVEN(1, "Maven"),
    NODE(2, "Node"),
    DOCKERFILE(3, "自定义 Dockerfile");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static BuildTypeEnum of(Integer code) {
        for (BuildTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
