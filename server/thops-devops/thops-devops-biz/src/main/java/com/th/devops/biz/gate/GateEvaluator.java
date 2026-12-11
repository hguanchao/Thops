package com.th.devops.biz.gate;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 门禁判定：支持 >=、<=、==，带 1e-6 容差
 */
@Component
public class GateEvaluator {

    private static final BigDecimal EPSILON = new BigDecimal("0.000001");

    /**
     * 判定
     *
     * @param actual    实际值
     * @param threshold 阈值
     * @param operator  比较符
     * @return 是否通过
     */
    public boolean evaluate(BigDecimal actual, BigDecimal threshold, String operator) {
        if (threshold == null) {
            // 无阈值时视为不阻断（例如仅采集指标）
            return true;
        }
        if (actual == null) {
            return false;
        }
        int compare;
        if (actual.subtract(threshold).abs().compareTo(EPSILON) <= 0) {
            compare = 0;
        } else {
            compare = actual.compareTo(threshold);
        }
        if (operator == null) {
            return false;
        }
        return switch (operator.trim()) {
            case ">=" -> compare >= 0;
            case "<=" -> compare <= 0;
            case "==" -> compare == 0;
            default -> false;
        };
    }
}
