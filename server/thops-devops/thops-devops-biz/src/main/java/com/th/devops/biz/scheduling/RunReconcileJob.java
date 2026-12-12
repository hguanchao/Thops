package com.th.devops.biz.scheduling;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.utils.CollUtil;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.Pipeline;
import com.th.devops.api.entity.Run;
import com.th.devops.api.entity.RunStage;
import com.th.devops.api.entity.RunTask;
import com.th.devops.api.enums.ExecutorTypeEnum;
import com.th.devops.api.enums.PrecheckStatusEnum;
import com.th.devops.api.enums.RunStatusEnum;
import com.th.devops.api.enums.StageStatusEnum;
import com.th.devops.api.enums.StageTypeEnum;
import com.th.devops.biz.constant.DevopsConst;
import com.th.devops.biz.jenkins.JenkinsClient;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.PipelineMapper;
import com.th.devops.biz.mapper.RunMapper;
import com.th.devops.biz.mapper.RunStageMapper;
import com.th.devops.biz.mapper.RunTaskMapper;
import com.th.devops.biz.precheck.PrecheckService;
import com.th.devops.biz.release.RunOrchestrator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.Date;
import java.util.List;

/**
 * Jenkins 状态轮询兜底
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RunReconcileJob {

    private final RunStageMapper runStageMapper;
    private final RunTaskMapper runTaskMapper;
    private final RunMapper runMapper;
    private final AppMapper appMapper;
    private final PipelineMapper pipelineMapper;
    private final JenkinsClient jenkinsClient;
    private final RunOrchestrator orchestrator;
    private final PrecheckService precheckService;

    /**
     * 每 60 秒收敛一次长时间运行中的 Jenkins 阶段
     */
    @Scheduled(fixedDelay = 60000)
    @SchedulerLock(name = "thopsRunReconcile", lockAtMostFor = "PT2M", lockAtLeastFor = "PT10S")
    public void reconcile() {
        Date stale = new Date(System.currentTimeMillis() - DevopsConst.RECONCILE_STALE_SECONDS * 1000);
        List<RunStage> stages = runStageMapper.selectList(Wrappers.<RunStage>lambdaQuery()
                .eq(RunStage::getStatus, StageStatusEnum.RUNNING.getCode())
                .lt(RunStage::getStartedAt, stale)
                .orderByAsc(RunStage::getStartedAt).last("limit 50"));
        for (RunStage stage : stages) {
            reconcileStage(stage);
        }
    }

    private void reconcileStage(RunStage stage) {
        Run run = runMapper.selectById(stage.getRunId());
        if (run == null) {
            return;
        }
        App app = appMapper.selectById(run.getAppId());
        Pipeline pipeline = pipelineMapper.selectById(run.getPipelineId());
        if (app == null || pipeline == null) {
            return;
        }
        if (RunStatusEnum.WAITING_APPROVAL.getCode().equals(run.getStatus())
                && StageTypeEnum.ADMISSION.getCode().equals(stage.getStageType())) {
            // 等待审批属于正常停留，不能按超时失败处理
            return;
        }
        if (stage.getBuildNo() == null || stage.getBuildNo() == 0) {
            long wait = stage.getStartedAt() == null ? 0
                    : (System.currentTimeMillis() - stage.getStartedAt().getTime()) / 1000;
            long limit = ExecutorTypeEnum.JENKINS.getCode().equals(stage.getExecutor())
                    || StageTypeEnum.ADMISSION.getCode().equals(stage.getStageType())
                    ? DevopsConst.RECONCILE_STALE_SECONDS : DevopsConst.RECONCILE_FAIL_SECONDS;
            if (wait > limit) {
                failStage(stage, run.getId(), "阶段长时间未开始执行，判定失败");
            }
            return;
        }
        String jobName = jenkinsClient.jobName(app.getCode(), pipeline.getCode());
        JsonNode info;
        try {
            info = jenkinsClient.buildInfo(jobName, stage.getBuildNo());
        } catch (Exception e) {
            log.warn("Reconcile query Jenkins failed, stageId={}", stage.getId(), e);
            return;
        }
        Date now = new Date();
        if (info != null && info.path("building").isBoolean() && !info.path("building").booleanValue()) {
            String result = info.path("result").isString() ? info.path("result").stringValue() : null;
            boolean success = "SUCCESS".equalsIgnoreCase(result);
            stage.setStatus(success ? StageStatusEnum.SUCCESS.getCode() : StageStatusEnum.FAILED.getCode());
            stage.setFinishedAt(now);
            stage.setDuration(duration(stage.getStartedAt(), now));
            if (!success) {
                stage.setErrorMsg("Jenkins 构建结果：" + result);
            }
            runStageMapper.updateById(stage);
            finishTasks(stage, success ? StageStatusEnum.SUCCESS : StageStatusEnum.FAILED,
                    success ? 0 : 1, success ? null : "Jenkins 构建结果：" + result);
            if (success && StageTypeEnum.PRECHECK.getCode().equals(stage.getStageType())) {
                try {
                    var review = precheckService.review(run, stage);
                    if (!PrecheckStatusEnum.PASS.getCode().equals(review.getStatus())) {
                        stage.setStatus(StageStatusEnum.FAILED.getCode());
                        stage.setErrorMsg("预检审查未通过：" + review.getSummary());
                        runStageMapper.updateById(stage);
                    }
                } catch (Exception e) {
                    stage.setStatus(StageStatusEnum.FAILED.getCode());
                    stage.setErrorMsg("预检审查异常：" + e.getMessage());
                    runStageMapper.updateById(stage);
                }
            }
            orchestrator.onStageFinished(run.getId());
            return;
        }
        long elapsed = stage.getStartedAt() == null ? 0 : (now.getTime() - stage.getStartedAt().getTime()) / 1000;
        if (elapsed > DevopsConst.RECONCILE_FAIL_SECONDS) {
            failStage(stage, run.getId(), "阶段超过 " + DevopsConst.RECONCILE_FAIL_SECONDS + " 秒未结束，判定失败");
        }
    }

    private void failStage(RunStage stage, Long runId, String message) {
        stage.setStatus(StageStatusEnum.FAILED.getCode());
        stage.setFinishedAt(new Date());
        stage.setDuration(duration(stage.getStartedAt(), stage.getFinishedAt()));
        stage.setErrorMsg(message);
        runStageMapper.updateById(stage);
        finishTasks(stage, StageStatusEnum.FAILED, 1, message);
        orchestrator.onStageFinished(runId);
    }

    private void finishTasks(RunStage stage, StageStatusEnum status, Integer exitCode, String message) {
        List<RunTask> tasks = runTaskMapper.selectList(Wrappers.<RunTask>lambdaQuery()
                .eq(RunTask::getStageId, stage.getId())
                .eq(RunTask::getStatus, StageStatusEnum.RUNNING.getCode()));
        Date now = new Date();
        for (RunTask task : tasks) {
            task.setStatus(status.getCode());
            task.setExitCode(exitCode);
            task.setFinishedAt(now);
            task.setDuration(duration(task.getStartedAt(), now));
            if (message != null) {
                task.setLogSegment(message);
            }
            runTaskMapper.updateById(task);
        }
    }

    private Integer duration(Date start, Date end) {
        if (start == null || end == null) {
            return null;
        }
        return (int) Math.max(0, (end.getTime() - start.getTime()) / 1000);
    }
}
