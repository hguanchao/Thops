package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 运行状态
 */
@Getter
@AllArgsConstructor
public enum RunStatusEnum implements CodeDesc {
    QUEUED(0, "排队中"),
    RUNNING(1, "运行中"),
    SUCCESS(2, "成功"),
    FAILED(3, "失败"),
    CANCELED(4, "已取消"),
    WAITING_APPROVAL(5, "等待审批");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static RunStatusEnum of(Integer code) {
        for (RunStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 是否终态
     *
     * @param code 状态编码
     * @return 是否终态
     */
    public static boolean isFinal(Integer code) {
        return SUCCESS.code.equals(code) || FAILED.code.equals(code)
                || CANCELED.code.equals(code);
    }
}
