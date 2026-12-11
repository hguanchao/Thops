package com.th.devops.biz.gate;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GateEvaluatorTest {

    private final GateEvaluator evaluator = new GateEvaluator();

    @Test
    void coverageThreshold() {
        assertTrue(evaluator.evaluate(new BigDecimal("80"), new BigDecimal("80"), ">="));
        assertFalse(evaluator.evaluate(new BigDecimal("70"), new BigDecimal("80"), ">="));
    }

    @Test
    void errorRateThreshold() {
        assertTrue(evaluator.evaluate(new BigDecimal("0.01"), new BigDecimal("0.01"), "<="));
        assertFalse(evaluator.evaluate(new BigDecimal("0.02"), new BigDecimal("0.01"), "<="));
    }

    @Test
    void equalsWithTolerance() {
        assertTrue(evaluator.evaluate(new BigDecimal("1.0000001"), BigDecimal.ONE, "=="));
        assertFalse(evaluator.evaluate(new BigDecimal("1.001"), BigDecimal.ONE, "=="));
    }

    @Test
    void missingActualFailsWhenThresholdConfigured() {
        assertFalse(evaluator.evaluate(null, BigDecimal.ONE, ">="));
        assertTrue(evaluator.evaluate(null, null, ">="));
    }
}
