package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通知事件
 */
@Getter
@AllArgsConstructor
public enum NotifyEventEnum implements CodeDesc {
    RUN_START(1, "运行开始"),
    RUN_SUCCESS(2, "运行成功"),
    RUN_FAILED(3, "运行失败"),
    APPROVAL_PENDING(4, "审批待处理"),
    APPROVAL_RESULT(5, "审批结果"),
    RELEASE_SUCCESS(6, "发布成功"),
    RELEASE_FAILED(7, "发布失败"),
    ROLLBACK_SUGGEST(8, "回滚建议");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static NotifyEventEnum of(Integer code) {
        for (NotifyEventEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 按名称取枚举
     *
     * @param name 名称
     * @return 枚举，未命中返回 null
     */
    public static NotifyEventEnum ofName(String name) {
        if (name == null) {
            return null;
        }
        for (NotifyEventEnum item : values()) {
            if (item.name().equalsIgnoreCase(name)) {
                return item;
            }
        }
        return null;
    }
}
