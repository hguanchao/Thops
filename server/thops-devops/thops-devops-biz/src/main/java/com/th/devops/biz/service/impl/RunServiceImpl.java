package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.security.utils.AuthUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.jdbc.provider.Page;
import com.th.devops.api.dto.RunStartDTO;
import com.th.devops.api.dto.StageCallbackDTO;
import com.th.devops.api.dto.CallbackTaskDTO;
import com.th.devops.api.dto.pipeline.PipelineDefinition;
import com.th.devops.api.dto.pipeline.StageDef;
import com.th.devops.api.dto.query.RunQuery;
import com.th.devops.api.entity.AiAnalysis;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.AppDeploy;
import com.th.devops.api.entity.Artifact;
import com.th.devops.api.entity.EnvVariable;
import com.th.devops.api.entity.Pipeline;
import com.th.devops.api.entity.Project;
import com.th.devops.api.entity.Run;
import com.th.devops.api.entity.RunStage;
import com.th.devops.api.entity.RunTask;
import com.th.devops.api.enums.AppStatusEnum;
import com.th.devops.api.enums.ApprovalStatusEnum;
import com.th.devops.api.enums.ApprovalTypeEnum;
import com.th.devops.api.enums.EnvTypeEnum;
import com.th.devops.api.enums.ExecutorTypeEnum;
import com.th.devops.api.enums.PrecheckStatusEnum;
import com.th.devops.api.enums.RunStatusEnum;
import com.th.devops.api.enums.StageStatusEnum;
import com.th.devops.api.enums.StageTypeEnum;
import com.th.devops.api.enums.TriggerTypeEnum;
import com.th.devops.api.vo.AiAnalysisVO;
import com.th.devops.api.vo.ArtifactVO;
import com.th.devops.api.vo.RunDetailVO;
import com.th.devops.api.vo.RunStageVO;
import com.th.devops.api.vo.RunTaskLogVO;
import com.th.devops.api.vo.RunTaskVO;
import com.th.devops.api.vo.RunVO;
import com.th.devops.biz.approval.ApprovalResolvedEvent;
import com.th.devops.biz.constant.DevopsConst;
import com.th.devops.biz.git.WebhookEvent;
import com.th.devops.biz.executor.DeployPlugins;
import com.th.devops.biz.mapper.AiAnalysisMapper;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.AppDeployMapper;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.ArtifactMapper;
import com.th.devops.biz.mapper.EnvVariableMapper;
import com.th.devops.biz.mapper.PipelineMapper;
import com.th.devops.biz.mapper.ProjectMapper;
import com.th.devops.biz.mapper.RunMapper;
import com.th.devops.biz.mapper.RunStageMapper;
import com.th.devops.biz.mapper.PrecheckReviewMapper;
import com.th.devops.biz.mapper.RunTaskMapper;
import com.th.devops.biz.pipeline.QuotaManager;
import com.th.devops.biz.pipeline.VariableResolver;
import com.th.devops.biz.precheck.PrecheckService;
import com.th.devops.biz.release.RunOrchestrator;
import com.th.devops.biz.service.IEnvVariableService;
import com.th.devops.biz.service.IPipelineService;
import com.th.devops.biz.service.IRunService;
import com.th.devops.biz.util.CallbackTimeUtil;
import com.th.devops.biz.util.LogUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 运行服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RunServiceImpl extends ServiceImpl<RunMapper, Run> implements IRunService {

    private final RunStageMapper runStageMapper;
    private final RunTaskMapper runTaskMapper;
    private final PrecheckReviewMapper precheckReviewMapper;
    private final AppMapper appMapper;
    private final PipelineMapper pipelineMapper;
    private final ProjectMapper projectMapper;
    private final AppEnvMapper appEnvMapper;
    private final AppDeployMapper appDeployMapper;
    private final ArtifactMapper artifactMapper;
    private final AiAnalysisMapper aiAnalysisMapper;
    private final EnvVariableMapper envVariableMapper;
    private final com.th.devops.biz.mapper.GateResultMapper gateResultMapper;
    private final IPipelineService pipelineService;
    private final IEnvVariableService envVariableService;
    private final VariableResolver variableResolver;
    private final PrecheckService precheckService;
    private final QuotaManager quotaManager;
    private final RedissonClient redissonClient;
    private final RunOrchestrator orchestrator;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long start(RunStartDTO body) {
        App app = requireApp(body.getAppId());
        if (AppStatusEnum.ARCHIVED.getCode().equals(app.getStatus())) {
            throw new ServiceException("应用已归档，禁止触发");
        }
        if (AppStatusEnum.DISABLED.getCode().equals(app.getStatus())) {
            throw new ServiceException("应用已停用，禁止触发");
        }
        Long pipelineId = body.getPipelineId() == null ? app.getMainPipelineId() : body.getPipelineId();
        if (pipelineId == null) {
            throw new ServiceException("应用未设置主流水线");
        }
        Pipeline pipeline = pipelineMapper.selectById(pipelineId);
        if (pipeline == null || !app.getId().equals(pipeline.getAppId())) {
            throw new ServiceException("流水线不存在或不属于该应用");
        }
        if (!AppStatusEnum.ENABLED.getCode().equals(pipeline.getStatus())) {
            throw new ServiceException("流水线已停用");
        }
        String branch = StrUtil.isBlank(body.getBranch()) ? app.getDefaultBranch() : body.getBranch();
        return createRun(app, pipeline, TriggerTypeEnum.MANUAL.getCode(), AuthUtil.getUserId(),
                AuthUtil.getAccount(), branch, body.getEnvId(), body.getCommitSha(), body.getBaseSha(),
                null, null, body.getVariables());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long startByWebhook(App app, Pipeline pipeline, WebhookEvent event) {
        if (AppStatusEnum.DISABLED.getCode().equals(app.getStatus())) {
            return null;
        }
        String lockKey = "thops:webhook:dedupe:" + pipeline.getId() + ":" + StrUtil.toStr(event.getCommitSha());
        RLock lock = redissonClient.getLock(lockKey);
        boolean locked;
        try {
            locked = lock.tryLock(1, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
        if (!locked) {
            return null;
        }
        try {
            PipelineDefinition definition = pipelineService.getDefinition(pipeline.getId(), null).definition();
            Long deployEnvId = firstPlatformEnvId(definition);
            for (Long stageEnvId : platformEnvIds(definition)) {
                AppEnv env = appEnvMapper.selectById(stageEnvId);
                if (env == null || !app.getId().equals(env.getAppId())) {
                    log.warn("Webhook run skipped, env not owned by app, appId={}, envId={}", app.getId(), stageEnvId);
                    return null;
                }
            }
            Long exists = count(Wrappers.<Run>lambdaQuery()
                    .eq(Run::getPipelineId, pipeline.getId())
                    .eq(Run::getCommitSha, event.getCommitSha())
                    .in(Run::getTriggerType, 1, 2, 4)) > 0
                    ? -1L : null;
            if (exists != null) {
                return null;
            }
            return createRun(app, pipeline, event.getTriggerType(), null, event.getAuthor(),
                    event.getTag() != null ? event.getTag() : event.getBranch(), deployEnvId,
                    event.getCommitSha(), event.getBaseSha(), event.getCommitMessage(), event.getDeliveryId(), null);
        } finally {
            releaseAfterCommit(lock);
        }
    }

    private void releaseAfterCommit(RLock lock) {
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override
                        public void afterCompletion(int status) {
                            if (lock.isHeldByCurrentThread()) {
                                lock.unlock();
                            }
                        }
                    });
        } else if (lock.isHeldByCurrentThread()) {
            lock.unlock();
        }
    }

    private Long createRun(App app, Pipeline pipeline, Integer triggerType, Long triggerUser,
                           String triggerAccount, String branch, Long envId, String commitSha, String baseSha,
                           String commitMessage, String deliveryId, Map<String, String> runVariables) {
        IPipelineService.PipelineVersionDefinition versionDefinition =
                pipelineService.getDefinition(pipeline.getId(), null);
        PipelineDefinition definition = versionDefinition.definition();
        Long platformEnvId = firstPlatformEnvId(definition);
        Long effectiveEnvId = envId == null ? platformEnvId : envId;
        // 手动触发选择的环境覆盖 DSL 中非生产阶段的环境，避免选环境与执行环境不一致
        AppEnv selectedEnv = envId == null ? null : appEnvMapper.selectById(envId);
        if (envId != null && (selectedEnv == null || !app.getId().equals(selectedEnv.getAppId()))) {
            throw new ServiceException("环境不属于该应用");
        }
        definition = applyManualEnv(definition, envId, triggerType, selectedEnv);
        for (Long stageEnvId : platformEnvIds(definition)) {
            AppEnv env = appEnvMapper.selectById(stageEnvId);
            if (env == null) {
                throw new ServiceException("流水线绑定的环境不存在");
            }
            if (!app.getId().equals(env.getAppId())) {
                throw new ServiceException("环境[" + env.getName() + "]不属于该应用");
            }
        }
        Run run = new Run();
        run.setAppId(app.getId());
        run.setPipelineId(pipeline.getId());
        run.setVersion(versionDefinition.version());
        run.setTriggerType(triggerType);
        run.setTriggerUser(triggerUser);
        run.setTriggerAccount(triggerAccount);
        run.setCommitSha(commitSha);
        run.setBaseSha(baseSha);
        run.setCommitMessage(commitMessage);
        run.setBranch(branch);
        run.setEnvId(effectiveEnvId);
        run.setStatus(RunStatusEnum.QUEUED.getCode());
        run.setDefinition(JsonUtil.toJson(definition));
        if (runVariables != null && !runVariables.isEmpty()) {
            run.setVariables(JsonUtil.toJson(runVariables));
        }
        run.setQueuedAt(new Date());
        run.setDeliveryId(deliveryId);
        boolean pipelineBusy = activePipelineRuns(pipeline.getId()) > 0;
        save(run);
        expandStages(run, definition);
        Project project = projectMapper.selectById(app.getProjectId());
        int permits = project == null || project.getMaxConcurrency() == null ? 5 : project.getMaxConcurrency();
        if (!pipelineBusy && quotaManager.tryAcquire(app.getProjectId(), permits)) {
            startAfterCommit(run.getId());
        }
        return run.getId();
    }

    /**
     * 事务提交后再启动编排，避免执行线程读不到未提交的运行与阶段
     *
     * @param runId 运行id
     */
    private void startAfterCommit(Long runId) {
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            orchestrator.start(runId);
                        }
                    });
        } else {
            orchestrator.start(runId);
        }
    }

    private void expandStages(Run run, PipelineDefinition definition) {
        if (definition.getStages() == null) {
            return;
        }
        int index = 1;
        for (StageDef stageDef : definition.getStages()) {
            RunStage stage = new RunStage();
            stage.setRunId(run.getId());
            stage.setStageKey(stageDef.getKey());
            stage.setStageName(stageDef.getName());
            stage.setStageType(stageDef.getType());
            stage.setExecutor(stageDef.getExecutor());
            stage.setStatus(StageStatusEnum.PENDING.getCode());
            stage.setOrderNum(index++);
            List<AppDeploy> deploys = List.of();
            if (StageTypeEnum.DEPLOY_NON_PROD.getCode().equals(stageDef.getType())) {
                Long envId = stageDef.getEnvId() == null ? run.getEnvId() : stageDef.getEnvId();
                if (envId != null) {
                    deploys = appDeployMapper.selectList(Wrappers.<AppDeploy>lambdaQuery()
                            .eq(AppDeploy::getEnvId, envId).orderByAsc(AppDeploy::getCreateTime));
                }
                if (deploys.isEmpty()) {
                    if (TriggerTypeEnum.MANUAL.getCode().equals(run.getTriggerType())) {
                        throw new ServiceException("环境尚未配置部署");
                    }
                    // webhook 触发时跳过未配置部署的部署阶段
                    stage.setStatus(StageStatusEnum.SKIPPED.getCode());
                }
            }
            runStageMapper.insert(stage);
            if (StageStatusEnum.SKIPPED.getCode().equals(stage.getStatus()) || stageDef.getTasks() == null) {
                continue;
            }
            for (var taskDef : stageDef.getTasks()) {
                if (deploys.isEmpty() || !DeployPlugins.isDeployPlugin(taskDef.getPlugin())) {
                    insertTask(run, stage, taskDef.getKey(), taskDef.getPlugin(), taskDef.getWith(), null);
                    continue;
                }
                // 部署任务按环境下的每条部署展开
                for (AppDeploy deploy : deploys) {
                    insertTask(run, stage, taskDef.getKey(), taskDef.getPlugin(), taskDef.getWith(), deploy);
                }
            }
        }
    }

    private void insertTask(Run run, RunStage stage, String taskKey, String plugin,
                            Map<String, Object> params, AppDeploy deploy) {
        RunTask task = new RunTask();
        task.setRunId(run.getId());
        task.setStageId(stage.getId());
        task.setTaskKey(taskKey);
        task.setPlugin(plugin);
        task.setDeployId(deploy == null ? null : deploy.getId());
        task.setDeployName(deploy == null ? null : deploy.getName());
        task.setParams(JsonUtil.toJson(params));
        task.setStatus(StageStatusEnum.PENDING.getCode());
        runTaskMapper.insert(task);
    }

    @Override
    public IPage<RunVO> pageList(RunQuery body) {
        LambdaQueryWrapper<Run> wrapper = Wrappers.<Run>lambdaQuery()
                .eq(ObjUtil.isNotEmpty(body.getAppId()), Run::getAppId, body.getAppId())
                .eq(ObjUtil.isNotEmpty(body.getPipelineId()), Run::getPipelineId, body.getPipelineId())
                .eq(ObjUtil.isNotEmpty(body.getStatus()), Run::getStatus, body.getStatus())
                .eq(StrUtil.isNotBlank(body.getBranch()), Run::getBranch, body.getBranch())
                .eq(ObjUtil.isNotEmpty(body.getTriggerType()), Run::getTriggerType, body.getTriggerType())
                .ge(StrUtil.isNotBlank(body.getStartTime()), Run::getCreateTime,
                        CallbackTimeUtil.parse(body.getStartTime()))
                .le(StrUtil.isNotBlank(body.getEndTime()), Run::getCreateTime,
                        CallbackTimeUtil.parse(body.getEndTime()))
                .orderByDesc(Run::getCreateTime);
        IPage<Run> page = page(Page.create(body), wrapper);
        IPage<RunVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        if (CollUtil.isEmpty(page.getRecords())) {
            result.setRecords(List.of());
            return result;
        }
        Map<Long, App> apps = appMapper.selectBatchIds(page.getRecords().stream()
                        .map(Run::getAppId).distinct().toList())
                .stream().collect(Collectors.toMap(App::getId, Function.identity()));
        Map<Long, Pipeline> pipelines = pipelineMapper.selectBatchIds(page.getRecords().stream()
                        .map(Run::getPipelineId).distinct().toList())
                .stream().collect(Collectors.toMap(Pipeline::getId, Function.identity()));
        result.setRecords(page.getRecords().stream().map(run -> toVO(run, apps, pipelines)).toList());
        return result;
    }

    @Override
    public RunDetailVO detail(Long id) {
        Run run = requireRun(id);
        RunDetailVO vo = BeanUtil.copy(run, RunDetailVO.class);
        App app = appMapper.selectById(run.getAppId());
        if (app != null) {
            vo.setAppCode(app.getCode());
            vo.setAppName(app.getName());
        }
        Pipeline pipeline = pipelineMapper.selectById(run.getPipelineId());
        if (pipeline != null) {
            vo.setPipelineCode(pipeline.getCode());
            vo.setPipelineName(pipeline.getName());
        }
        List<RunStage> stages = runStageMapper.selectList(Wrappers.<RunStage>lambdaQuery()
                .eq(RunStage::getRunId, id).orderByAsc(RunStage::getOrderNum));
        List<RunTask> tasks = runTaskMapper.selectList(Wrappers.<RunTask>lambdaQuery()
                .eq(RunTask::getRunId, id).orderByAsc(RunTask::getId));
        Map<Long, List<RunTask>> taskGroups = tasks.stream()
                .collect(Collectors.groupingBy(RunTask::getStageId));
        vo.setStages(stages.stream().map(stage -> {
            RunStageVO stageVO = BeanUtil.copy(stage, RunStageVO.class);
            stageVO.setTasks(BeanUtil.copy(taskGroups.getOrDefault(stage.getId(), List.of()), RunTaskVO.class));
            return stageVO;
        }).toList());
        Artifact artifact = artifactMapper.selectOne(Wrappers.<Artifact>lambdaQuery()
                .eq(Artifact::getRunId, id).last("limit 1"));
        if (artifact != null) {
            vo.setArtifact(BeanUtil.copy(artifact, ArtifactVO.class));
        }
        AiAnalysis analysis = aiAnalysisMapper.selectOne(Wrappers.<AiAnalysis>lambdaQuery()
                .eq(AiAnalysis::getRunId, id).last("limit 1"));
        if (analysis != null) {
            vo.setAiAnalysis(BeanUtil.copy(analysis, AiAnalysisVO.class));
        }
        vo.setGates(gateResultMapper.selectList(Wrappers.<com.th.devops.api.entity.GateResult>lambdaQuery()
                        .eq(com.th.devops.api.entity.GateResult::getRunId, id)
                        .orderByAsc(com.th.devops.api.entity.GateResult::getCreateTime))
                .stream().map(item -> BeanUtil.copy(item, com.th.devops.api.vo.GateResultVO.class)).toList());
        var precheck = precheckReviewMapper.selectOne(Wrappers.<com.th.devops.api.entity.PrecheckReview>lambdaQuery()
                .eq(com.th.devops.api.entity.PrecheckReview::getRunId, id).last("limit 1"));
        if (precheck != null) {
            var precheckVO = BeanUtil.copy(precheck, com.th.devops.api.vo.PrecheckReviewVO.class);
            if (StrUtil.isNotBlank(precheck.getFindings())) {
                try {
                    precheckVO.setFindings(JsonUtil.toBean(precheck.getFindings(),
                            new tools.jackson.core.type.TypeReference<java.util.List<
                                    com.th.devops.api.vo.PrecheckReviewVO.Finding>>() {
                            }));
                } catch (Exception e) {
                    precheckVO.setFindings(java.util.List.of());
                }
            }
            vo.setPrecheck(precheckVO);
        }
        return vo;
    }

    @Override
    public List<RunTaskLogVO> logs(Long runId, String stageKey, String taskKey) {
        requireRun(runId);
        List<RunStage> stages = runStageMapper.selectList(Wrappers.<RunStage>lambdaQuery()
                .eq(RunStage::getRunId, runId));
        Map<Long, RunStage> stageMap = stages.stream()
                .collect(Collectors.toMap(RunStage::getId, Function.identity()));
        List<RunTask> tasks = runTaskMapper.selectList(Wrappers.<RunTask>lambdaQuery()
                .eq(RunTask::getRunId, runId)
                .eq(runId != null && StrUtil.isNotBlank(taskKey), RunTask::getTaskKey, taskKey)
                .orderByAsc(RunTask::getId));
        List<RunTaskLogVO> result = new ArrayList<>();
        int totalBytes = 0;
        for (RunTask task : tasks) {
            RunStage stage = stageMap.get(task.getStageId());
            if (stage == null || (StrUtil.isNotBlank(stageKey) && !stageKey.equals(stage.getStageKey()))) {
                continue;
            }
            String content = task.getLogSegment();
            if (content == null) {
                continue;
            }
            int bytes = content.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
            boolean truncated = false;
            if (totalBytes + bytes > DevopsConst.LOG_SEGMENT_MAX_BYTES) {
                content = LogUtil.truncate(content, DevopsConst.LOG_SEGMENT_MAX_BYTES - totalBytes);
                truncated = true;
            }
            totalBytes += content.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
            RunTaskLogVO vo = new RunTaskLogVO();
            vo.setTaskId(task.getId());
            vo.setStageKey(stage.getStageKey());
            vo.setTaskKey(task.getTaskKey());
            vo.setPlugin(task.getPlugin());
            vo.setContent(content);
            vo.setTruncated(truncated);
            vo.setUpdateTime(task.getUpdateTime());
            result.add(vo);
            if (totalBytes >= DevopsConst.LOG_SEGMENT_MAX_BYTES) {
                break;
            }
        }
        return result;
    }

    @Override
    public boolean cancel(Long id) {
        Run run = requireRun(id);
        if (RunStatusEnum.isFinal(run.getStatus())) {
            throw new ServiceException("运行已结束，无法取消");
        }
        orchestrator.cancel(id, "用户取消");
        return true;
    }

    @Override
    public void stageCallback(StageCallbackDTO body) {
        Run run = requireRun(body.getRunId());
        if (RunStatusEnum.isFinal(run.getStatus())) {
            return;
        }
        RunStage stage = runStageMapper.selectOne(Wrappers.<RunStage>lambdaQuery()
                .eq(RunStage::getRunId, body.getRunId())
                .eq(RunStage::getStageKey, body.getStageKey())
                .last("limit 1"));
        if (stage == null) {
            throw new ServiceException("阶段不存在");
        }
        if (StageStatusEnum.SUCCESS.getCode().equals(stage.getStatus())
                || StageStatusEnum.FAILED.getCode().equals(stage.getStatus())
                || StageStatusEnum.CANCELED.getCode().equals(stage.getStatus())) {
            // 幂等：重复回调只更新不推进
            return;
        }
        List<String> secrets = secretValues(run);
        if (body.getBuildNo() != null && body.getBuildNo() > 0) {
            stage.setBuildNo(body.getBuildNo());
            if (run.getBuildNo() == null || run.getBuildNo() == 0) {
                run.setBuildNo(body.getBuildNo());
                updateById(run);
            }
        }
        int status = body.getStatus() != null ? body.getStatus()
                : (body.getExitCode() != null && body.getExitCode() == 0
                ? StageStatusEnum.SUCCESS.getCode() : StageStatusEnum.FAILED.getCode());
        Date started = CallbackTimeUtil.parse(body.getStartedAt());
        Date finished = CallbackTimeUtil.parse(body.getFinishedAt());
        if (started != null) {
            stage.setStartedAt(started);
        }
        stage.setFinishedAt(finished == null ? new Date() : finished);
        stage.setDuration(duration(stage.getStartedAt(), stage.getFinishedAt()));
        stage.setStatus(status);
        String tail = LogUtil.truncate(LogUtil.redact(body.getLogTail(), secrets),
                DevopsConst.LOG_SEGMENT_MAX_BYTES);
        if (status == StageStatusEnum.FAILED.getCode()) {
            stage.setErrorMsg(LogUtil.tailLines(tail, 20));
        }
        runStageMapper.updateById(stage);
        Map<String, CallbackTaskDTO> taskResults = body.getTasks() == null ? Map.of()
                : body.getTasks().stream().filter(item -> item.getTaskKey() != null)
                .collect(Collectors.toMap(CallbackTaskDTO::getTaskKey, Function.identity(), (a, b) -> b));
        List<RunTask> tasks = runTaskMapper.selectList(Wrappers.<RunTask>lambdaQuery()
                .eq(RunTask::getStageId, stage.getId()).orderByAsc(RunTask::getId));
        boolean tailAssigned = false;
        for (RunTask task : tasks) {
            CallbackTaskDTO dto = taskResults.get(task.getTaskKey());
            if (dto != null) {
                task.setStatus(dto.getStatus() == null ? status : dto.getStatus());
                task.setExitCode(dto.getExitCode());
                task.setLogSegment(LogUtil.truncate(LogUtil.redact(dto.getLog(), secrets),
                        DevopsConst.LOG_SEGMENT_MAX_BYTES));
                task.setFinishedAt(new Date());
                task.setDuration(duration(task.getStartedAt(), task.getFinishedAt()));
            } else {
                // 回调未带任务明细时，用阶段结果收敛任务，避免任务永久停在运行中
                task.setStatus(status);
                task.setExitCode(body.getExitCode());
                if (!tailAssigned && StrUtil.isNotBlank(tail)) {
                    task.setLogSegment(tail);
                    tailAssigned = true;
                }
            }
            runTaskMapper.updateById(task);
        }
        if (StageStatusEnum.SUCCESS.getCode().equals(status)
                && StageTypeEnum.PRECHECK.getCode().equals(stage.getStageType())) {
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
        orchestrator.onStageFinished(body.getRunId());
    }

    @Override
    public void gateFailed(Long runId, String stageKey, String taskKey, String message) {
        Run run = requireRun(runId);
        RunStage stage = runStageMapper.selectOne(Wrappers.<RunStage>lambdaQuery()
                .eq(RunStage::getRunId, runId).eq(RunStage::getStageKey, stageKey).last("limit 1"));
        if (stage == null || !StageStatusEnum.RUNNING.getCode().equals(stage.getStatus())) {
            return;
        }
        boolean stageContinue = stageContinueOnFail(run, stageKey);
        boolean taskContinue = StrUtil.isNotBlank(taskKey) && taskContinueOnFail(run, stageKey, taskKey);
        if (!stageContinue && !taskContinue) {
            stage.setStatus(StageStatusEnum.FAILED.getCode());
            stage.setFinishedAt(new Date());
            stage.setDuration(duration(stage.getStartedAt(), stage.getFinishedAt()));
            stage.setErrorMsg(message);
            runStageMapper.updateById(stage);
        }
        orchestrator.onStageFinished(runId);
    }

    private boolean taskContinueOnFail(Run run, String stageKey, String taskKey) {
        PipelineDefinition definition = parseDefinition(run.getDefinition());
        if (definition.getStages() == null) {
            return false;
        }
        StageDef stage = definition.getStages().stream()
                .filter(item -> stageKey.equals(item.getKey()))
                .findFirst().orElse(null);
        if (stage == null || stage.getTasks() == null) {
            return false;
        }
        return stage.getTasks().stream()
                .filter(task -> taskKey.equals(task.getKey()))
                .anyMatch(task -> Boolean.TRUE.equals(task.getContinueOnFail()));
    }

    @Override
    public void cancelInternal(Long runId, String reason) {
        orchestrator.cancel(runId, reason);
    }

    /**
     * 运行审批完成后恢复或终止运行
     *
     * @param event 审批事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onApprovalResolved(ApprovalResolvedEvent event) {
        if (event.runId() == null || !ApprovalTypeEnum.RUN.getCode().equals(event.type())) {
            return;
        }
        Run run = getById(event.runId());
        if (run == null || RunStatusEnum.isFinal(run.getStatus())) {
            return;
        }
        RunStage stage = runStageMapper.selectOne(Wrappers.<RunStage>lambdaQuery()
                .eq(RunStage::getRunId, event.runId())
                .eq(RunStage::getStageKey, event.stageKey())
                .last("limit 1"));
        if (stage == null) {
            return;
        }
        Date now = new Date();
        if (ApprovalStatusEnum.APPROVED.equals(event.status())) {
            stage.setStatus(StageStatusEnum.SUCCESS.getCode());
            stage.setFinishedAt(now);
            stage.setDuration(duration(stage.getStartedAt(), now));
            runStageMapper.updateById(stage);
            run.setStatus(RunStatusEnum.RUNNING.getCode());
            updateById(run);
        } else {
            stage.setStatus(StageStatusEnum.FAILED.getCode());
            stage.setFinishedAt(now);
            stage.setDuration(duration(stage.getStartedAt(), now));
            stage.setErrorMsg("审批未通过：" + StrUtil.toStr(event.comment()));
            runStageMapper.updateById(stage);
        }
        orchestrator.onStageFinished(run.getId());
    }

    private boolean stageContinueOnFail(Run run, String stageKey) {
        PipelineDefinition definition = parseDefinition(run.getDefinition());
        return definition.getStages().stream()
                .filter(stage -> stageKey.equals(stage.getKey()))
                .anyMatch(stage -> Boolean.TRUE.equals(stage.getContinueOnFail()));
    }

    private List<String> secretValues(Run run) {
        PipelineDefinition definition = parseDefinition(run.getDefinition());
        List<EnvVariable> envVariables = run.getEnvId() == null ? List.of()
                : envVariableMapper.selectList(Wrappers.<EnvVariable>lambdaQuery()
                .eq(EnvVariable::getEnvId, run.getEnvId()));
        try {
            return variableResolver.secretValues(definition.getVariables(), envVariables);
        } catch (Exception e) {
            return List.of();
        }
    }

    private Run requireRun(Long id) {
        Run run = getById(id);
        if (run == null) {
            throw new ServiceException("运行不存在");
        }
        return run;
    }

    private App requireApp(Long id) {
        App app = appMapper.selectById(id);
        if (app == null) {
            throw new ServiceException("应用不存在");
        }
        return app;
    }

    private long activePipelineRuns(Long pipelineId) {
        return count(Wrappers.<Run>lambdaQuery()
                .eq(Run::getPipelineId, pipelineId)
                .in(Run::getStatus, RunStatusEnum.QUEUED.getCode(), RunStatusEnum.RUNNING.getCode(),
                        RunStatusEnum.WAITING_APPROVAL.getCode()));
    }

    private Long firstPlatformEnvId(PipelineDefinition definition) {
        return platformEnvIds(definition).stream().findFirst().orElse(null);
    }

    private List<Long> platformEnvIds(PipelineDefinition definition) {
        if (definition == null || definition.getStages() == null) {
            return List.of();
        }
        return definition.getStages().stream()
                .filter(stage -> StageTypeEnum.DEPLOY_NON_PROD.getCode().equals(stage.getType())
                        || StageTypeEnum.PRODUCTION_RELEASE.getCode().equals(stage.getType()))
                .map(StageDef::getEnvId)
                .filter(ObjUtil::isNotEmpty)
                .distinct()
                .toList();
    }

    /**
     * 手动触发时用所选环境覆盖非生产部署/集成测试阶段的绑定环境，
     * 生产环境不覆盖以免把非生产阶段绑到生产。返回副本，不污染流水线定义缓存。
     */
    static PipelineDefinition applyManualEnv(PipelineDefinition definition, Long envId, Integer triggerType,
                                             AppEnv env) {
        if (envId == null || !TriggerTypeEnum.MANUAL.getCode().equals(triggerType)
                || definition == null || definition.getStages() == null || definition.getStages().isEmpty()
                || env == null || EnvTypeEnum.PROD.getCode().equals(env.getType())) {
            return definition;
        }
        PipelineDefinition result = BeanUtil.copy(definition, PipelineDefinition.class);
        List<StageDef> stages = definition.getStages().stream().map(stage -> {
            StageDef copy = BeanUtil.copy(stage, StageDef.class);
            if (StageTypeEnum.DEPLOY_NON_PROD.getCode().equals(copy.getType())
                    || StageTypeEnum.INTEGRATION_TEST.getCode().equals(copy.getType())) {
                copy.setEnvId(envId);
            }
            return copy;
        }).toList();
        result.setStages(stages);
        return result;
    }

    private PipelineDefinition parseDefinition(String json) {
        if (StrUtil.isBlank(json)) {
            return new PipelineDefinition();
        }
        try {
            return JsonUtil.toBean(json, PipelineDefinition.class);
        } catch (Exception e) {
            return new PipelineDefinition();
        }
    }

    private Integer duration(Date start, Date end) {
        if (start == null || end == null) {
            return null;
        }
        return (int) Math.max(0, (end.getTime() - start.getTime()) / 1000);
    }

    private RunVO toVO(Run run, Map<Long, App> apps, Map<Long, Pipeline> pipelines) {
        RunVO vo = BeanUtil.copy(run, RunVO.class);
        App app = apps.get(run.getAppId());
        if (app != null) {
            vo.setAppCode(app.getCode());
            vo.setAppName(app.getName());
        }
        Pipeline pipeline = pipelines.get(run.getPipelineId());
        if (pipeline != null) {
            vo.setPipelineCode(pipeline.getCode());
            vo.setPipelineName(pipeline.getName());
        }
        return vo;
    }
}
