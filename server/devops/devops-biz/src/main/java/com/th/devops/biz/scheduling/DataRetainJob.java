package com.th.devops.biz.scheduling;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.devops.api.entity.Approval;
import com.th.devops.api.entity.Artifact;
import com.th.devops.api.entity.Run;
import com.th.devops.api.entity.RunStage;
import com.th.devops.api.entity.RunTask;
import com.th.devops.api.enums.RunStatusEnum;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.ApprovalMapper;
import com.th.devops.biz.mapper.ArtifactMapper;
import com.th.devops.biz.mapper.AuditLogMapper;
import com.th.devops.biz.mapper.RunMapper;
import com.th.devops.biz.mapper.RunStageMapper;
import com.th.devops.biz.mapper.RunTaskMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 数据保留：运行/日志 90 天，审计 1 年
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataRetainJob {

    private final RunMapper runMapper;
    private final RunStageMapper runStageMapper;
    private final RunTaskMapper runTaskMapper;
    private final ArtifactMapper artifactMapper;
    private final ApprovalMapper approvalMapper;
    private final AuditLogMapper auditLogMapper;
    private final AuditService auditService;
    private final DevopsProperties properties;

    /**
     * 每日 04:30 清理过期数据
     */
    @Scheduled(cron = "0 30 4 * * ?")
    @SchedulerLock(name = "thopsDataRetain", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void clean() {
        try {
            int runRetainDays = properties.getRunRetainDays() == null ? 90 : properties.getRunRetainDays();
            Date runCutoff = Date.from(LocalDateTime.now().minusDays(runRetainDays)
                    .atZone(ZoneId.systemDefault()).toInstant());
            List<Run> runs = runMapper.selectList(Wrappers.<Run>lambdaQuery()
                    .lt(Run::getFinishedAt, runCutoff)
                    .in(Run::getStatus, RunStatusEnum.SUCCESS.getCode(), RunStatusEnum.FAILED.getCode(),
                            RunStatusEnum.CANCELED.getCode())
                    .orderByAsc(Run::getFinishedAt).last("limit 500"));
            for (Run run : runs) {
                if (artifactMapper.selectCount(Wrappers.<Artifact>lambdaQuery()
                        .eq(Artifact::getRunId, run.getId())) > 0) {
                    // 有制品引用的运行保留，保证制品/发布追溯链
                    continue;
                }
                runTaskMapper.purgeByRunId(run.getId());
                runStageMapper.purgeByRunId(run.getId());
                approvalMapper.purgeByRunId(run.getId());
                runMapper.purgeById(run.getId());
                auditService.record("clean", "run", run.getId(), null, Map.of("reason", "retention"));
            }
            int auditRetainDays = properties.getAuditRetainDays() == null ? 365 : properties.getAuditRetainDays();
            Date auditCutoff = Date.from(LocalDateTime.now().minusDays(auditRetainDays)
                    .atZone(ZoneId.systemDefault()).toInstant());
            int auditDeleted = auditLogMapper.purgeBefore(auditCutoff);
            if (auditDeleted > 0) {
                auditService.record("clean", "audit", null, null, Map.of("deleted", auditDeleted));
            }
        } catch (Exception e) {
            log.error("Data retention job failed", e);
        }
    }
}
