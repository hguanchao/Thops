package com.th.devops.biz.insight;

import com.th.devops.api.vo.DoraVO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DoraCalculatorTest {

    @Test
    void percentilePicksCorrectPosition() {
        assertEquals(2.0, DoraCalculator.percentile(List.of(1.0, 2.0, 3.0, 4.0), 0.5));
        assertEquals(4.0, DoraCalculator.percentile(List.of(1.0, 2.0, 3.0, 4.0), 0.95));
        assertEquals(0.0, DoraCalculator.percentile(List.of(), 0.95));
    }

    @Test
    void gradeEliteWhenAllMetricsGood() {
        DoraVO vo = new DoraVO();
        vo.setDeployFrequency(2.0);
        vo.setLeadTimeHours(12.0);
        vo.setChangeFailureRate(0.05);
        vo.setRecoveryHours(8.0);
        assertEquals("ELITE", DoraCalculator.grade(vo));
    }

    @Test
    void gradeLowWhenNoData() {
        assertEquals("LOW", DoraCalculator.grade(new DoraVO()));
    }
}
