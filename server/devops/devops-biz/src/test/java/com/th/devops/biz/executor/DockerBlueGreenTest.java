package com.th.devops.biz.executor;

import com.th.devops.api.entity.Release;
import com.th.devops.api.enums.ReleaseStrategyEnum;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 发布策略枚举覆盖灰度/蓝绿
 */
class DockerBlueGreenTest {

    @Test
    void strategyEnumCoversBlueGreenAndCanary() {
        assertEquals("蓝绿", ReleaseStrategyEnum.of(3).getDesc());
        assertEquals("灰度", ReleaseStrategyEnum.of(4).getDesc());
        assertNull(ReleaseStrategyEnum.of(99));
    }

    @Test
    void releaseCanCarryExtendedStrategy() {
        Release release = new Release();
        release.setStrategy(ReleaseStrategyEnum.BLUE_GREEN.getCode());
        assertNotNull(ReleaseStrategyEnum.of(release.getStrategy()));
        assertEquals(ReleaseStrategyEnum.BLUE_GREEN, ReleaseStrategyEnum.of(release.getStrategy()));
    }
}
