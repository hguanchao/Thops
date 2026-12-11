package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 审批状态
 */
@Getter
@AllArgsConstructor
public enum ApprovalStatusEnum implements CodeDesc {
    PENDING(0, "待处理"),
    APPROVED(1, "通过"),
    REJECTED(2, "拒绝"),
    EXPIRED(3, "过期");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static ApprovalStatusEnum of(Integer code) {
        for (ApprovalStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
