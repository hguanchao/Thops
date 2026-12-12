package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * AI 归因反馈
 */
@Getter
@AllArgsConstructor
public enum AiFeedbackEnum implements CodeDesc {
    USEFUL(1, "有用"),
    USELESS(2, "无用");

    private final Integer code;
    private final String desc;

    public static AiFeedbackEnum of(Integer code) {
        for (AiFeedbackEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
