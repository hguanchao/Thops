package com.th.devops.biz.scheduling;

import com.th.devops.biz.service.IArtifactService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 制品保留策略清理
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ArtifactCleanJob {

    private final IArtifactService artifactService;

    /**
     * 每日 03:00 清理超出保留数量的旧制品
     */
    @Scheduled(cron = "0 0 3 * * ?")
    @SchedulerLock(name = "thopsArtifactClean", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void clean() {
        try {
            artifactService.clean();
        } catch (Exception e) {
            log.error("Artifact clean job failed", e);
        }
    }
}
