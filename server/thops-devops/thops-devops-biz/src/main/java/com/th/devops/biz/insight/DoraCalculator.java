package com.th.devops.biz.insight;

import com.th.devops.api.vo.DoraVO;

import java.util.List;

/**
 * DORA 深度指标计算（分位数与等级）
 */
public final class DoraCalculator {

    private DoraCalculator() {
    }

    /**
     * 分位数：升序取 ceil(n*p)-1 位置
     */
    public static Double percentile(List<Double> values, double p) {
        if (values == null || values.isEmpty()) {
            return 0D;
        }
        List<Double> sorted = values.stream().sorted().toList();
        int index = (int) Math.ceil(sorted.size() * p) - 1;
        return round(sorted.get(Math.max(0, Math.min(index, sorted.size() - 1))));
    }

    /**
     * 综合等级：四项指标各计 1 分
     */
    public static String grade(DoraVO vo) {
        if (vo == null) {
            return "LOW";
        }
        int score = 0;
        if (value(vo.getDeployFrequency()) >= 1) score++;
        if (lead(vo.getLeadTimeHours()) <= 24) score++;
        if (value(vo.getChangeFailureRate()) <= 0.15) score++;
        if (lead(vo.getRecoveryHours()) <= 24) score++;
        return switch (score) {
            case 4 -> "ELITE";
            case 3 -> "HIGH";
            case 2 -> "MEDIUM";
            default -> "LOW";
        };
    }

    private static double value(Double number) {
        return number == null ? 0 : number;
    }

    private static double lead(Double hours) {
        // 无数据时按不达标处理，避免空数据被误判为卓越
        return hours == null || hours <= 0 ? Double.MAX_VALUE : hours;
    }

    private static Double round(Double value) {
        return Math.round(value * 100) / 100.0;
    }
}
