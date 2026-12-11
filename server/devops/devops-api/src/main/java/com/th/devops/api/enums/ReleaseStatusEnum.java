package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 发布状态
 */
@Getter
@AllArgsConstructor
public enum ReleaseStatusEnum implements CodeDesc {
    DRAFT(0, "草稿"),
    PENDING_APPROVAL(1, "待审批"),
    APPROVED(2, "审批通过"),
    DEPLOYING(3, "部署中"),
    DEPLOYED(4, "已部署"),
    FAILED(5, "失败"),
    ROLLED_BACK(6, "已回滚"),
    REJECTED(7, "已拒绝"),
    EXPIRED(8, "已过期"),
    CANCELED(9, "已取消");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static ReleaseStatusEnum of(Integer code) {
        for (ReleaseStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 是否成功态：已部署或已回滚
     *
     * @param code 状态编码
     * @return 是否成功
     */
    public static boolean isSuccess(Integer code) {
        return DEPLOYED.code.equals(code) || ROLLED_BACK.code.equals(code);
    }
}
