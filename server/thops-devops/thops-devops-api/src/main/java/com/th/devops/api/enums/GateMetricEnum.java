package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 门禁指标
 */
@Getter
@AllArgsConstructor
public enum GateMetricEnum implements CodeDesc {
    COVERAGE(1, "代码覆盖率"),
    BRANCH_COVERAGE(2, "分支覆盖率"),
    QUALITY_RATING(3, "质量评级"),
    CRITICAL_VULN(4, "严重漏洞数"),
    HIGH_VULN(5, "高危漏洞数"),
    SAST_FINDING(6, "SAST问题数"),
    SMOKE(7, "冒烟检查"),
    ERROR_RATE(8, "错误率"),
    P95(9, "P95延迟"),
    SUCCESS_RATE(10, "成功率");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static GateMetricEnum of(Integer code) {
        for (GateMetricEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 按名称取枚举，兼容回调中的指标名
     *
     * @param name 指标名
     * @return 枚举，未命中返回 null
     */
    public static GateMetricEnum ofName(String name) {
        if (name == null) {
            return null;
        }
        for (GateMetricEnum item : values()) {
            if (item.name().equalsIgnoreCase(name)) {
                return item;
            }
        }
        return null;
    }
}
