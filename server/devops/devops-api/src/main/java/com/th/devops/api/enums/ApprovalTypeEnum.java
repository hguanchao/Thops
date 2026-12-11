package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 审批类型
 */
@Getter
@AllArgsConstructor
public enum ApprovalTypeEnum implements CodeDesc {
    RELEASE(1, "发布审批"),
    EXEMPT(2, "门禁豁免"),
    RUN(3, "流水线审批");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static ApprovalTypeEnum of(Integer code) {
        for (ApprovalTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
