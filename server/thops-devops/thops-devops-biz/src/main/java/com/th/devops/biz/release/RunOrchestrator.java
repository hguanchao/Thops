package com.th.devops.biz.release;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.dto.pipeline.PipelineDefinition;
import com.th.devops.api.dto.pipeline.StageDef;
import com.th.devops.api.dto.pipeline.TaskDef;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.AppDeploy;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.Artifact;
import com.th.devops.api.entity.Pipeline;
import com.th.devops.api.entity.Run;
import com.th.devops.api.entity.RunStage;
import com.th.devops.api.entity.RunTask;
import com.th.devops.api.enums.EnvTypeEnum;
import com.th.devops.api.enums.ExecutorTypeEnum;
import com.th.devops.api.enums.FlagEnum;
import com.th.devops.api.enums.NotifyEventEnum;
import com.th.devops.api.enums.RunStatusEnum;
import com.th.devops.api.enums.ScriptModeEnum;
import com.th.devops.api.enums.StageStatusEnum;
import com.th.devops.api.enums.StageTypeEnum;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.constant.DevopsConst;
import com.th.devops.biz.executor.DeployPlugins;
import com.th.devops.biz.executor.ExecutorRegistry;
import com.th.devops.biz.executor.StepContext;
import com.th.devops.biz.executor.StepExecutor;
import com.th.devops.biz.executor.StepResult;
import com.th.devops.biz.jenkins.JenkinsClient;
import com.th.devops.biz.jenkins.JenkinsJobSyncer;
import com.th.devops.biz.mapper.AppDeployMapper;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.ArtifactMapper;
import com.th.devops.biz.mapper.PipelineMapper;
import com.th.devops.biz.mapper.RunMapper;
import com.th.devops.biz.mapper.RunStageMapper;
import com.th.devops.biz.mapper.RunTaskMapper;
import com.th.devops.biz.pipeline.QuotaManager;
import com.th.devops.biz.pipeline.RunFinishedEvent;
import com.th.devops.biz.pipeline.VariableResolver;
import com.th.devops.biz.service.IAppDeployService;
import com.th.devops.biz.service.IApprovalService;
import com.th.devops.biz.service.IEnvVariableService;
import com.th.devops.biz.service.IReleaseService;
import com.th.devops.biz.service.INotifyService;
import com.th.devops.biz.util.LogUtil;
import com.th.devops.biz.util.MaskUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 运行编排器：按依赖推进阶段，Jenkins 与平台执行体统一调度
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RunOrchestrator {

    private final RunMapper runMapper;
    private final RunStageMapper runStageMapper;
    private final RunTaskMapper runTaskMapper;
    private final AppMapper appMapper;
    private final PipelineMapper pipelineMapper;
    private final AppEnvMapper appEnvMapper;
    private final AppDeployMapper appDeployMapper;
    private final ArtifactMapper artifactMapper;
    private final IEnvVariableService envVariableService;
    private final CipherTemplate cipherTemplate;
    private final IAppDeployService appDeployService;
    private final IApprovalService approvalService;
    private final IReleaseService releaseService;
    private final INotifyService notifyService;
    private final VariableResolver variableResolver;
    private final JenkinsJobSyncer jenkinsJobSyncer;
    private final JenkinsClient jenkinsClient;
    private final ExecutorRegistry executorRegistry;
    private final QuotaManager quotaManager;
    private final DevopsProperties properties;
    private final ApplicationEventPublisher eventPublisher;
    private final ExecutorService stageExecutor;

    private final ExecutorService taskExecutor = Executors.newVirtualThreadPerTaskExecutor();

    private final Map<Long, ReentrantLock> locks = new ConcurrentHashMap<>();

    /**
     * 启动运行
     *
     * @param runId 运行id
     */
    public boolean start(Long runId) {
        Run run = runMapper.selectById(runId);
        if (run == null || !RunStatusEnum.QUEUED.getCode().equals(run.getStatus())) {
            return false;
        }
        Date now = new Date();
        run.setStatus(RunStatusEnum.RUNNING.getCode());
        run.setStartedAt(now);
        if (run.getQueuedAt() == null) {
            run.setQueuedAt(now);
        }
        runMapper.updateById(run);
        notifyRun(run, NotifyEventEnum.RUN_START);
        advance(runId);
        return true;
    }

    /**
     * 推进运行：执行所有依赖已满足的阶段
     *
     * @param runId 运行id
     */
    public void advance(Long runId) {
        ReentrantLock lock = locks.computeIfAbsent(runId, id -> new ReentrantLock());
        lock.lock();
        try {
            Run run = runMapper.selectById(runId);
            if (run == null || RunStatusEnum.isFinal(run.getStatus())) {
                return;
            }
            List<RunStage> stages = runStageMapper.selectList(Wrappers.<RunStage>lambdaQuery()
                    .eq(RunStage::getRunId, runId).orderByAsc(RunStage::getOrderNum));
            if (stages.isEmpty()) {
                completeRun(run, stages, true, null);
                return;
            }
            PipelineDefinition definition = parseDefinition(run.getDefinition());
            Map<String, StageDef> stageDefs = stageDefs(definition);
            for (RunStage stage : stages) {
                if (StageStatusEnum.FAILED.getCode().equals(stage.getStatus())
                        && !continueOnFail(stageDefs.get(stage.getStageKey()))) {
                    failRun(run, stage.getStageName() + "失败：" + StrUtil.toStr(stage.getErrorMsg()));
                    return;
                }
            }
            if (stages.stream().allMatch(stage -> terminal(stage.getStatus()))) {
                boolean success = stages.stream().noneMatch(stage -> StageStatusEnum.FAILED.getCode().equals(stage.getStatus())
                        && !continueOnFail(stageDefs.get(stage.getStageKey())));
                completeRun(run, stages, success, null);
                return;
            }
            if (stages.stream().anyMatch(stage -> StageStatusEnum.RUNNING.getCode().equals(stage.getStatus()))) {
                return;
            }
            List<RunStage> ready = stages.stream()
                    .filter(stage -> StageStatusEnum.PENDING.getCode().equals(stage.getStatus()))
                    .filter(stage -> dependenciesSatisfied(stage, stages, stageDefs))
                    .toList();
            if (ready.isEmpty()) {
                failRun(run, "阶段依赖无法满足，运行无法继续");
                return;
            }
            Date now = new Date();
            for (RunStage stage : ready) {
                stage.setStatus(StageStatusEnum.RUNNING.getCode());
                stage.setStartedAt(now);
                runStageMapper.updateById(stage);
                stageExecutor.submit(() -> executeStage(runId, stage.getId()));
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * 取消运行
     *
     * @param runId  运行id
     * @param reason 原因
     */
    public void cancel(Long runId, String reason) {
        ReentrantLock lock = locks.computeIfAbsent(runId, id -> new ReentrantLock());
        lock.lock();
        try {
            Run run = runMapper.selectById(runId);
            if (run == null || RunStatusEnum.isFinal(run.getStatus())) {
                return;
            }
            Date now = new Date();
            run.setStatus(RunStatusEnum.CANCELED.getCode());
            run.setFinishedAt(now);
            run.setDuration(duration(run.getStartedAt(), now));
            run.setErrorMsg(reason);
            runMapper.updateById(run);
            List<RunStage> stages = runStageMapper.selectList(Wrappers.<RunStage>lambdaQuery()
                    .eq(RunStage::getRunId, runId));
            App app = appMapper.selectById(run.getAppId());
            Pipeline pipeline = pipelineMapper.selectById(run.getPipelineId());
            for (RunStage stage : stages) {
                if (!terminal(stage.getStatus())) {
                    stage.setStatus(StageStatusEnum.CANCELED.getCode());
                    stage.setFinishedAt(now);
                    stage.setDuration(duration(stage.getStartedAt(), now));
                    runStageMapper.updateById(stage);
                    if (stage.getBuildNo() != null && stage.getBuildNo() > 0
                            && app != null && pipeline != null) {
                        jenkinsClient.abort(jenkinsClient.jobName(app.getCode(), pipeline.getCode()),
                                stage.getBuildNo());
                    }
                }
            }
            runTaskMapper.update(null, Wrappers.<RunTask>lambdaUpdate()
                    .eq(RunTask::getRunId, runId)
                    .in(RunTask::getStatus, StageStatusEnum.PENDING.getCode(), StageStatusEnum.RUNNING.getCode())
                    .set(RunTask::getStatus, StageStatusEnum.CANCELED.getCode())
                    .set(RunTask::getFinishedAt, now));
            if (app != null && run.getStartedAt() != null) {
                // 排队中的运行尚未占用配额，不能释放，否则会放大项目并发上限
                quotaManager.release(app.getProjectId());
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * 平台阶段执行完成后由外部触发推进
     *
     * @param runId 运行id
     */
    public void onStageFinished(Long runId) {
        advance(runId);
    }

    private void executeStage(Long runId, Long stageId) {
        RunStage stage = runStageMapper.selectById(stageId);
        if (stage == null || !StageStatusEnum.RUNNING.getCode().equals(stage.getStatus())) {
            return;
        }
        try {
            Run run = runMapper.selectById(runId);
            if (run == null) {
                throw new IllegalStateException("运行不存在");
            }
            if (ExecutorTypeEnum.JENKINS.getCode().equals(stage.getExecutor())) {
                executeJenkins(run, stage);
            } else {
                executePlatform(run, stage);
            }
        } catch (Throwable e) {
            // 线程池任务不能静默失败，任何异常都要收敛阶段状态
            log.error("Execute stage failed, runId={}, stage={}", runId, stage.getStageKey(), e);
            finishStage(stage, false, e.getMessage());
            advance(runId);
        }
    }

    private void executeJenkins(Run run, RunStage stage) {
        App app = appMapper.selectById(run.getAppId());
        Pipeline pipeline = pipelineMapper.selectById(run.getPipelineId());
        if (app == null || pipeline == null) {
            throw new IllegalStateException("应用或流水线不存在");
        }
        String tasksJson = buildTasksJson(run, stage.getStageKey());
        int buildNo = jenkinsJobSyncer.trigger(app, pipeline, run, stage, tasksJson);
        if (buildNo <= 0) {
            throw new IllegalStateException("Jenkins 未返回构建号");
        }
        Run latest = runMapper.selectById(run.getId());
        if (latest != null && RunStatusEnum.CANCELED.getCode().equals(latest.getStatus())) {
            // 取消发生在触发请求期间：拿到构建号后立即中止，避免 Jenkins 继续执行
            jenkinsClient.abort(jenkinsClient.jobName(app.getCode(), pipeline.getCode()), buildNo);
            return;
        }
        stage.setBuildNo(buildNo);
        runStageMapper.updateById(stage);
        Date now = new Date();
        List<RunTask> tasks = runTaskMapper.selectList(Wrappers.<RunTask>lambdaQuery()
                .eq(RunTask::getStageId, stage.getId()));
        for (RunTask task : tasks) {
            task.setStatus(StageStatusEnum.RUNNING.getCode());
            task.setStartedAt(now);
            runTaskMapper.updateById(task);
        }
        if (run.getBuildNo() == null || run.getBuildNo() == 0) {
            run.setBuildNo(buildNo);
            runMapper.updateById(run);
        }
    }

    private void executePlatform(Run run, RunStage stage) {
        StageTypeEnum type = StageTypeEnum.of(stage.getStageType());
        if (type == null) {
            throw new IllegalStateException("阶段类型不合法");
        }
        if (type == StageTypeEnum.ADMISSION) {
            approvalService.createForRun(run, stage, admissionEnvId(run));
            run.setStatus(RunStatusEnum.WAITING_APPROVAL.getCode());
            runMapper.updateById(run);
            return;
        }
        if (type == StageTypeEnum.PRODUCTION_RELEASE) {
            executeProductionRelease(run, stage);
            return;
        }
        if (type != StageTypeEnum.DEPLOY_NON_PROD && type != StageTypeEnum.INTEGRATION_TEST) {
            throw new IllegalStateException("阶段类型[" + type.getDesc() + "]不支持平台执行");
        }
        Artifact artifact = artifactMapper.selectOne(Wrappers.<Artifact>lambdaQuery()
                .eq(Artifact::getRunId, run.getId()).last("limit 1"));
        Map<String, Object> targetConfig = Map.of();
        Map<String, Object> deployParams = Map.of();
        AppEnv deployEnv = null;
        if (type == StageTypeEnum.DEPLOY_NON_PROD) {
            if (artifact == null) {
                throw new IllegalStateException("未找到本次运行登记的制品，无法部署");
            }
            Long envId = stageEnvId(run, stage);
            if (envId == null) {
                throw new IllegalStateException("部署阶段未绑定环境");
            }
            deployEnv = appEnvMapper.selectById(envId);
            if (deployEnv == null) {
                throw new IllegalStateException("部署环境不存在");
            }
            if (!run.getAppId().equals(deployEnv.getAppId())) {
                throw new IllegalStateException("环境不属于该应用");
            }
            if (EnvTypeEnum.PROD.getCode().equals(deployEnv.getType())) {
                throw new IllegalStateException("部署非生产阶段不能绑定生产环境");
            }
        }
        Map<String, String> vars = variables(run);
        List<String> secrets = new ArrayList<>(secretValues(run));
        Long deployEnvId = type == StageTypeEnum.DEPLOY_NON_PROD ? stageEnvId(run, stage) : null;
        Map<String, String> envVars = deployEnvId == null ? Map.of()
                : envVariableService.resolvedValues(deployEnvId);
        if (deployEnvId != null) {
            secrets.addAll(envVariableService.secretValues(deployEnvId));
        }
        List<RunTask> tasks = runTaskMapper.selectList(Wrappers.<RunTask>lambdaQuery()
                .eq(RunTask::getStageId, stage.getId()).orderByAsc(RunTask::getId));
        boolean stageFailed = false;
        boolean stageContinueOnFail = stageContinue(run, stage.getStageKey());
        for (RunTask task : tasks) {
            Date start = new Date();
            task.setStatus(StageStatusEnum.RUNNING.getCode());
            task.setStartedAt(start);
            runTaskMapper.updateById(task);
            StepContext context = new StepContext();
            context.setAppId(run.getAppId());
            context.setRunId(run.getId());
            context.setTargetConfig(targetConfig);
            context.setDeployParams(deployParams);
            context.setTaskParams(variableResolver.resolveParams(parseMap(task.getParams()), vars));
            context.setEnvVars(envVars);
            context.setSensitiveValues(secrets);
            context.setStrategy(1);
            String plugin = task.getPlugin();
            AppDeploy deploy = null;
            if (deployEnv != null && task.getDeployId() != null) {
                deploy = appDeployMapper.selectById(task.getDeployId());
                if (deploy == null) {
                    throw new IllegalStateException("部署配置不存在：" + StrUtil.toStr(task.getDeployName()));
                }
                context.setTargetConfig(appDeployService.targetConfig(deploy));
                context.setDeployParams(parseMap(deploy.getDeployParams()));
                context.getTargetConfig().forEach((key, value) -> {
                    if (value != null && MaskUtil.isSensitiveKey(key)) {
                        secrets.add(String.valueOf(value));
                    }
                });
                applyScriptContext(context, deploy);
                // 执行器由环境的部署方式决定，与流水线里填写的部署插件无关
                plugin = DeployPlugins.pluginOf(deployEnv.getDeployType());
            }
            if (artifact != null) {
                context.setImage(artifact.getImage());
                context.setTag(artifact.getTag());
            }
            StepResult result;
            try {
                StepExecutor executor = executorRegistry.get(plugin);
                int timeout = taskTimeout(run, stage.getStageKey(), task.getTaskKey());
                result = executeWithTimeout(executor, context, timeout);
            } catch (Exception e) {
                result = StepResult.fail(1, e.getMessage(), null);
            }
            Date finish = new Date();
            task.setStatus(result.isSuccess() ? StageStatusEnum.SUCCESS.getCode()
                    : StageStatusEnum.FAILED.getCode());
            task.setExitCode(result.getExitCode());
            task.setFinishedAt(finish);
            task.setDuration(duration(start, finish));
            task.setLogSegment(LogUtil.truncate(LogUtil.redact(result.getLog(), secrets),
                    DevopsConst.LOG_SEGMENT_MAX_BYTES));
            runTaskMapper.updateById(task);
            if (!result.isSuccess()) {
                if (taskContinue(run, stage.getStageKey(), task.getTaskKey())) {
                    continue;
                }
                if (deploy != null && FlagEnum.YES.getCode().equals(deploy.getContinueOnError())) {
                    // 该部署配置允许失败后继续下一条部署
                    stageFailed = true;
                    continue;
                }
                if (stageContinueOnFail) {
                    stageFailed = true;
                    continue;
                }
                finishStage(stage, false, result.getMessage());
                advance(run.getId());
                return;
            }
        }
        finishStage(stage, !stageFailed, stageFailed ? "存在失败任务" : null);
        advance(run.getId());
    }

    /**
     * 生产发布阶段：只提交发布单，实际部署/审批/回滚仍由 M6 发布流程执行
     *
     * @param run   运行
     * @param stage 生产发布阶段
     */
    private void executeProductionRelease(Run run, RunStage stage) {
        Artifact artifact = artifactMapper.selectOne(Wrappers.<Artifact>lambdaQuery()
                .eq(Artifact::getRunId, run.getId()).last("limit 1"));
        if (artifact == null) {
            throw new IllegalStateException("未找到本次运行登记的制品，无法提交发布单");
        }
        Long envId = stageEnvId(run, stage);
        if (envId == null) {
            throw new IllegalStateException("生产发布阶段未绑定环境");
        }
        Long releaseId = releaseService.createFromRun(run, envId, artifact, "流水线生产发布 run#" + run.getId());
        Date now = new Date();
        RunTask task = new RunTask();
        task.setRunId(run.getId());
        task.setStageId(stage.getId());
        task.setTaskKey("release");
        task.setPlugin("release");
        task.setParams(JsonUtil.toJson(Map.of("envId", envId, "releaseId", releaseId)));
        task.setStatus(StageStatusEnum.SUCCESS.getCode());
        task.setExitCode(0);
        task.setStartedAt(now);
        task.setFinishedAt(now);
        task.setDuration(0);
        task.setLogSegment("已提交发布单 #" + releaseId + "，后续审批/部署请在发布中心跟踪");
        runTaskMapper.insert(task);
        finishStage(stage, true, null);
        advance(run.getId());
    }

    /**
     * 准入阶段使用的审批环境：优先生产发布阶段绑定的环境，未配置时退回运行环境
     *
     * @param run 运行
     * @return 环境id
     */
    private Long admissionEnvId(Run run) {
        PipelineDefinition definition = parseDefinition(run.getDefinition());
        if (definition.getStages() != null) {
            Long prodEnvId = definition.getStages().stream()
                    .filter(item -> StageTypeEnum.PRODUCTION_RELEASE.getCode().equals(item.getType()))
                    .map(StageDef::getEnvId)
                    .filter(ObjUtil::isNotEmpty)
                    .findFirst().orElse(null);
            if (prodEnvId != null) {
                return prodEnvId;
            }
        }
        return run.getEnvId();
    }

    private Long stageEnvId(Run run, RunStage stage) {
        StageDef stageDef = stageDefs(parseDefinition(run.getDefinition())).get(stage.getStageKey());
        return stageDef != null && stageDef.getEnvId() != null ? stageDef.getEnvId() : run.getEnvId();
    }

    private void finishStage(RunStage stage, boolean success, String error) {
        Date now = new Date();
        stage.setStatus(success ? StageStatusEnum.SUCCESS.getCode() : StageStatusEnum.FAILED.getCode());
        stage.setFinishedAt(now);
        stage.setDuration(duration(stage.getStartedAt(), now));
        stage.setErrorMsg(error);
        runStageMapper.updateById(stage);
    }

    private void completeRun(Run run, List<RunStage> stages, boolean success, String error) {
        Date now = new Date();
        run.setStatus(success ? RunStatusEnum.SUCCESS.getCode() : RunStatusEnum.FAILED.getCode());
        run.setFinishedAt(now);
        run.setDuration(duration(run.getStartedAt(), now));
        run.setErrorMsg(error);
        runMapper.updateById(run);
        releaseQuota(run);
        if (success) {
            notifyRun(run, NotifyEventEnum.RUN_SUCCESS);
        }
        // 失败通知由 AI 归因完成后统一发送，卡片带上归因摘要
        eventPublisher.publishEvent(new RunFinishedEvent(run.getId(), success));
    }

    private void failRun(Run run, String error) {
        Date now = new Date();
        App app = appMapper.selectById(run.getAppId());
        Pipeline pipeline = pipelineMapper.selectById(run.getPipelineId());
        List<RunStage> stages = runStageMapper.selectList(Wrappers.<RunStage>lambdaQuery()
                .eq(RunStage::getRunId, run.getId()));
        for (RunStage stage : stages) {
            if (!terminal(stage.getStatus())) {
                stage.setStatus(StageStatusEnum.CANCELED.getCode());
                stage.setFinishedAt(now);
                runStageMapper.updateById(stage);
                // 失败后中止仍在 Jenkins 上执行的并行阶段
                if (stage.getBuildNo() != null && stage.getBuildNo() > 0 && app != null && pipeline != null) {
                    jenkinsClient.abort(jenkinsClient.jobName(app.getCode(), pipeline.getCode()), stage.getBuildNo());
                }
            }
        }
        run.setStatus(RunStatusEnum.FAILED.getCode());
        run.setFinishedAt(now);
        run.setDuration(duration(run.getStartedAt(), now));
        run.setErrorMsg(error);
        runMapper.updateById(run);
        releaseQuota(run);
        eventPublisher.publishEvent(new RunFinishedEvent(run.getId(), false));
    }

    private void releaseQuota(Run run) {
        App app = appMapper.selectById(run.getAppId());
        if (app != null) {
            quotaManager.release(app.getProjectId());
        }
    }

    private void notifyRun(Run run, NotifyEventEnum event) {
        App app = appMapper.selectById(run.getAppId());
        Pipeline pipeline = pipelineMapper.selectById(run.getPipelineId());
        Map<String, Object> context = new HashMap<>();
        context.put("appName", app == null ? "-" : app.getCode() + " / " + app.getName());
        context.put("pipelineName", pipeline == null ? "-" : pipeline.getName());
        if (run.getEnvId() != null) {
            AppEnv env = appEnvMapper.selectById(run.getEnvId());
            context.put("envType", env == null ? null : env.getType());
            context.put("envName", env == null ? "-" : env.getName());
        }
        RunStatusEnum status = RunStatusEnum.of(run.getStatus());
        context.put("statusText", status == null ? "-" : status.getDesc());
        context.put("triggerAccount", run.getTriggerAccount());
        context.put("url", properties.getGatewayBaseUrl() + "/runs/" + run.getId());
        if (run.getDuration() != null) {
            context.put("duration", run.getDuration() + "s");
        }
        notifyService.dispatch(event, context);
    }

    private String buildTasksJson(Run run, String stageKey) {
        PipelineDefinition definition = parseDefinition(run.getDefinition());
        StageDef stageDef = stageDefs(definition).get(stageKey);
        if (stageDef == null || stageDef.getTasks() == null) {
            return "[]";
        }
        Map<String, String> vars = variables(run);
        List<Map<String, Object>> tasks = new ArrayList<>();
        for (TaskDef task : stageDef.getTasks()) {
            Map<String, Object> item = new HashMap<>();
            item.put("key", task.getKey());
            item.put("plugin", task.getPlugin());
            item.put("with", variableResolver.resolveParams(task.getWith(), vars));
            item.put("timeout", task.getTimeout());
            item.put("continueOnFail", task.getContinueOnFail());
            tasks.add(item);
        }
        return JsonUtil.toJson(tasks);
    }

    private List<String> secretValues(Run run) {
        PipelineDefinition definition = parseDefinition(run.getDefinition());
        try {
            return variableResolver.secretValues(definition.getVariables(),
                    run.getEnvId() == null ? List.of() : envVariableService.listForRun(run.getEnvId()));
        } catch (Exception e) {
            return List.of();
        }
    }

    private Map<String, String> variables(Run run) {
        App app = appMapper.selectById(run.getAppId());
        Pipeline pipeline = pipelineMapper.selectById(run.getPipelineId());
        PipelineDefinition definition = parseDefinition(run.getDefinition());
        Map<String, String> runVars = new HashMap<>();
        if (StrUtil.isNotBlank(run.getVariables())) {
            try {
                Map<String, String> userVars = JsonUtil.toBean(run.getVariables(), Map.class);
                if (userVars != null) {
                    runVars.putAll(userVars);
                }
            } catch (Exception e) {
                log.warn("Invalid run variables, runId={}", run.getId(), e);
            }
        }
        runVars.put("APP_CODE", app == null ? "" : app.getCode());
        runVars.put("PIPELINE_CODE", pipeline == null ? "" : pipeline.getCode());
        runVars.put("BRANCH", run.getBranch() == null ? "" : run.getBranch());
        runVars.put("COMMIT_SHA", run.getCommitSha() == null ? "" : run.getCommitSha());
        runVars.put("GIT_COMMIT", run.getCommitSha() == null ? "" : run.getCommitSha());
        runVars.put("BUILD_NUMBER", run.getBuildNo() == null ? "0" : String.valueOf(run.getBuildNo()));
        return variableResolver.merge(definition.getVariables(),
                run.getEnvId() == null ? List.of() : envVariableService.listForRun(run.getEnvId()), runVars);
    }

    private boolean dependenciesSatisfied(RunStage stage, List<RunStage> stages,
                                          Map<String, StageDef> defs) {
        StageDef def = defs.get(stage.getStageKey());
        if (def == null || CollUtil.isEmpty(def.getDependsOn())) {
            return true;
        }
        for (String dependency : def.getDependsOn()) {
            RunStage dep = stages.stream()
                    .filter(item -> item.getStageKey().equals(dependency)).findFirst().orElse(null);
            if (dep == null) {
                return false;
            }
            if (StageStatusEnum.SUCCESS.getCode().equals(dep.getStatus())
                    || StageStatusEnum.SKIPPED.getCode().equals(dep.getStatus())) {
                continue;
            }
            if (StageStatusEnum.FAILED.getCode().equals(dep.getStatus())
                    && continueOnFail(defs.get(dependency))) {
                continue;
            }
            return false;
        }
        return true;
    }

    private boolean stageContinue(Run run, String stageKey) {
        return continueOnFail(stageDefs(parseDefinition(run.getDefinition())).get(stageKey));
    }

    private void applyScriptContext(StepContext context, AppDeploy deploy) {
        context.setScriptMode(deploy.getScriptMode());
        context.setScriptPath(deploy.getScriptPath());
        context.setScriptShell(deploy.getScriptShell());
        context.setContinueOnError(deploy.getContinueOnError());
        if (ScriptModeEnum.INLINE.getCode().equals(deploy.getScriptMode())
                && StrUtil.isNotBlank(deploy.getScriptCipher())) {
            try {
                context.setScript(cipherTemplate.decrypt(deploy.getScriptCipher()));
            } catch (Exception e) {
                throw new IllegalStateException("部署脚本解密失败");
            }
        }
    }

    private int taskTimeout(Run run, String stageKey, String taskKey) {
        StageDef stageDef = stageDefs(parseDefinition(run.getDefinition())).get(stageKey);
        if (stageDef == null || stageDef.getTasks() == null) {
            return 0;
        }
        TaskDef task = stageDef.getTasks().stream()
                .filter(item -> taskKey.equals(item.getKey()))
                .findFirst().orElse(null);
        return task == null || task.getTimeout() == null ? 0 : task.getTimeout();
    }

    private StepResult executeWithTimeout(StepExecutor executor, StepContext context, int timeoutSeconds) {
        if (timeoutSeconds <= 0) {
            return executor.execute(context);
        }
        Future<StepResult> future = taskExecutor.submit(() -> executor.execute(context));
        try {
            return future.get(timeoutSeconds, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            return StepResult.fail(124, "任务执行超时（" + timeoutSeconds + "秒）",
                    String.join("\n", context.getLogs()));
        } catch (Exception e) {
            future.cancel(true);
            return StepResult.fail(1, "任务执行失败：" + e.getMessage(), String.join("\n", context.getLogs()));
        }
    }

    private boolean taskContinue(Run run, String stageKey, String taskKey) {
        StageDef stageDef = stageDefs(parseDefinition(run.getDefinition())).get(stageKey);
        if (stageDef == null || stageDef.getTasks() == null) {
            return false;
        }
        return stageDef.getTasks().stream()
                .filter(task -> taskKey.equals(task.getKey()))
                .anyMatch(task -> Boolean.TRUE.equals(task.getContinueOnFail()));
    }

    private boolean continueOnFail(StageDef stageDef) {
        return stageDef != null && Boolean.TRUE.equals(stageDef.getContinueOnFail());
    }

    private boolean terminal(Integer status) {
        return StageStatusEnum.SUCCESS.getCode().equals(status)
                || StageStatusEnum.FAILED.getCode().equals(status)
                || StageStatusEnum.SKIPPED.getCode().equals(status)
                || StageStatusEnum.CANCELED.getCode().equals(status);
    }

    private Map<String, StageDef> stageDefs(PipelineDefinition definition) {
        Map<String, StageDef> map = new HashMap<>();
        if (definition != null && definition.getStages() != null) {
            definition.getStages().forEach(stage -> map.put(stage.getKey(), stage));
        }
        return map;
    }

    private PipelineDefinition parseDefinition(String json) {
        if (StrUtil.isBlank(json)) {
            return new PipelineDefinition();
        }
        return JsonUtil.toBean(json, PipelineDefinition.class);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseMap(String json) {
        if (StrUtil.isBlank(json)) {
            return new HashMap<>();
        }
        Map<String, Object> map = JsonUtil.toBean(json, Map.class);
        return map == null ? new HashMap<>() : map;
    }

    private Integer duration(Date start, Date end) {
        if (start == null || end == null) {
            return null;
        }
        return (int) Math.max(0, (end.getTime() - start.getTime()) / 1000);
    }
}
