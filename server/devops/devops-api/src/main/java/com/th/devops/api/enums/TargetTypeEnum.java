package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 部署目标类型
 */
@Getter
@AllArgsConstructor
public enum TargetTypeEnum implements CodeDesc {
    SSH(1, "SSH主机"),
    DOCKER(2, "Docker主机"),
    K8S(3, "K8s集群");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static TargetTypeEnum of(Integer code) {
        for (TargetTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
