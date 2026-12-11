package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 发布策略
 */
@Getter
@AllArgsConstructor
public enum ReleaseStrategyEnum implements CodeDesc {
    ROLLING(1, "滚动"),
    RESTART(2, "重启"),
    BLUE_GREEN(3, "蓝绿"),
    CANARY(4, "灰度");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static ReleaseStrategyEnum of(Integer code) {
        for (ReleaseStrategyEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
