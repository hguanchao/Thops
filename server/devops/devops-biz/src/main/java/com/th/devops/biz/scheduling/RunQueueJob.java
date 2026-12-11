package com.th.devops.biz.scheduling;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.utils.CollUtil;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.Project;
import com.th.devops.api.entity.Run;
import com.th.devops.api.enums.RunStatusEnum;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.ProjectMapper;
import com.th.devops.biz.mapper.RunMapper;
import com.th.devops.biz.pipeline.QuotaManager;
import com.th.devops.biz.release.RunOrchestrator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;

/**
 * 排队运行调度：配额释放后按创建顺序启动
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RunQueueJob {

    private static final long QUEUE_TIMEOUT_MS = 30 * 60 * 1000L;

    private final RunMapper runMapper;
    private final AppMapper appMapper;
    private final ProjectMapper projectMapper;
    private final QuotaManager quotaManager;
    private final RunOrchestrator orchestrator;

    /**
     * 每 10 秒检查一次排队运行
     */
    @Scheduled(fixedDelay = 10000)
    @SchedulerLock(name = "thopsRunQueue", lockAtMostFor = "PT1M", lockAtLeastFor = "PT5S")
    public void startQueued() {
        List<Run> queued = runMapper.selectList(Wrappers.<Run>lambdaQuery()
                .eq(Run::getStatus, RunStatusEnum.QUEUED.getCode())
                .orderByAsc(Run::getCreateTime).last("limit 50"));
        if (CollUtil.isEmpty(queued)) {
            return;
        }
        for (Run run : queued) {
            if (run.getQueuedAt() != null
                    && System.currentTimeMillis() - run.getQueuedAt().getTime() > QUEUE_TIMEOUT_MS) {
                run.setStatus(RunStatusEnum.FAILED.getCode());
                run.setErrorMsg("排队超时，已取消");
                run.setFinishedAt(new Date());
                run.setDuration(run.getStartedAt() == null ? null
                        : (int) Math.max(0, (run.getFinishedAt().getTime() - run.getStartedAt().getTime()) / 1000));
                runMapper.updateById(run);
                continue;
            }
            App app = appMapper.selectById(run.getAppId());
            if (app == null) {
                continue;
            }
            long active = runMapper.selectCount(Wrappers.<Run>lambdaQuery()
                    .eq(Run::getPipelineId, run.getPipelineId())
                    .ne(Run::getId, run.getId())
                    .in(Run::getStatus, RunStatusEnum.RUNNING.getCode(),
                            RunStatusEnum.WAITING_APPROVAL.getCode()));
            if (active > 0) {
                continue;
            }
            Project project = projectMapper.selectById(app.getProjectId());
            int permits = project == null || project.getMaxConcurrency() == null ? 5 : project.getMaxConcurrency();
            if (!quotaManager.tryAcquire(app.getProjectId(), permits)) {
                // 保持排队顺序，前面的没拿到配额时后面的不插队
                break;
            }
            try {
                if (!orchestrator.start(run.getId())) {
                    quotaManager.release(app.getProjectId());
                }
            } catch (Exception e) {
                quotaManager.release(app.getProjectId());
                log.error("Start queued run failed, runId={}", run.getId(), e);
            }
        }
    }
}
