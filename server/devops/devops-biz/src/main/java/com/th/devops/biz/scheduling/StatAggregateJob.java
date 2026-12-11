package com.th.devops.biz.scheduling;

import com.th.devops.biz.service.IInsightService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 每日统计预聚合
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StatAggregateJob {

    private final IInsightService insightService;

    /**
     * 每日 02:00 聚合 T-1
     */
    @Scheduled(cron = "0 0 2 * * ?")
    @SchedulerLock(name = "thopsStatAggregate", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void aggregate() {
        try {
            insightService.aggregate(LocalDate.now().minusDays(1).toString());
        } catch (Exception e) {
            log.error("Stat aggregate job failed", e);
        }
    }
}
