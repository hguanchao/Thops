package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 阶段状态
 */
@Getter
@AllArgsConstructor
public enum StageStatusEnum implements CodeDesc {
    PENDING(0, "未开始"),
    RUNNING(1, "运行中"),
    SUCCESS(2, "成功"),
    FAILED(3, "失败"),
    SKIPPED(4, "已跳过"),
    CANCELED(5, "已取消");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static StageStatusEnum of(Integer code) {
        for (StageStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
