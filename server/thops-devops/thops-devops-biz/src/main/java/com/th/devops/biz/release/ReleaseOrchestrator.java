package com.th.devops.biz.release;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.Artifact;
import com.th.devops.api.entity.Release;
import com.th.devops.api.entity.ReleaseDeploy;
import com.th.devops.api.entity.ReleaseStage;
import com.th.devops.api.enums.FlagEnum;
import com.th.devops.api.enums.NotifyEventEnum;
import com.th.devops.api.enums.ReleaseStatusEnum;
import com.th.devops.api.enums.ScriptModeEnum;
import com.th.devops.api.enums.StageStatusEnum;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.constant.DevopsConst;
import com.th.devops.biz.executor.DeployPlugins;
import com.th.devops.biz.executor.ExecutorRegistry;
import com.th.devops.biz.executor.StepContext;
import com.th.devops.biz.executor.StepExecutor;
import com.th.devops.biz.executor.StepResult;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.ArtifactMapper;
import com.th.devops.biz.mapper.ReleaseDeployMapper;
import com.th.devops.biz.mapper.ReleaseMapper;
import com.th.devops.biz.mapper.ReleaseStageMapper;
import com.th.devops.biz.service.IEnvVariableService;
import com.th.devops.biz.service.IGateService;
import com.th.devops.biz.service.INotifyService;
import com.th.devops.biz.util.DeployConfigUtil;
import com.th.devops.biz.util.LogUtil;
import com.th.devops.biz.util.MaskUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;

/**
 * 发布编排：逐条部署 → 冒烟，失败保留现场
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReleaseOrchestrator {

    private final ReleaseMapper releaseMapper;
    private final ReleaseStageMapper releaseStageMapper;
    private final ReleaseDeployMapper releaseDeployMapper;
    private final AppMapper appMapper;
    private final AppEnvMapper appEnvMapper;
    private final ArtifactMapper artifactMapper;
    private final IEnvVariableService envVariableService;
    private final CipherTemplate cipherTemplate;
    private final ExecutorRegistry executorRegistry;
    private final IGateService gateService;
    private final INotifyService notifyService;
    private final DevopsProperties properties;
    private final ExecutorService stageExecutor;

    /**
     * 启动发布执行（异步）
     *
     * @param releaseId 发布id
     */
    public void start(Long releaseId) {
        Release release = releaseMapper.selectById(releaseId);
        if (release == null || !ReleaseStatusEnum.APPROVED.getCode().equals(release.getStatus())) {
            return;
        }
        release.setStatus(ReleaseStatusEnum.DEPLOYING.getCode());
        release.setStartedAt(new Date());
        releaseMapper.updateById(release);
        stageExecutor.submit(() -> execute(releaseId));
    }

    private void execute(Long releaseId) {
        try {
            Release release = releaseMapper.selectById(releaseId);
            if (release == null || !ReleaseStatusEnum.DEPLOYING.getCode().equals(release.getStatus())) {
                return;
            }
            List<ReleaseStage> stages = releaseStageMapper.selectList(Wrappers.<ReleaseStage>lambdaQuery()
                    .eq(ReleaseStage::getReleaseId, releaseId).orderByAsc(ReleaseStage::getOrderNum));
            for (ReleaseStage stage : stages) {
                if (ReleaseStatusEnum.CANCELED.getCode().equals(releaseMapper.selectById(releaseId).getStatus())) {
                    return;
                }
                if (!StageStatusEnum.PENDING.getCode().equals(stage.getStatus())) {
                    continue;
                }
                if ("approval".equals(stage.getStageKey())) {
                    finishStage(stage, StageStatusEnum.SKIPPED, null, null);
                    continue;
                }
                if ("deploy".equals(stage.getStageKey())) {
                    StepResult result = executeDeploy(release, stage);
                    if (!result.isSuccess()) {
                        failRelease(release, stage, result.getMessage());
                        return;
                    }
                    continue;
                }
                if ("smoke".equals(stage.getStageKey())) {
                    StepResult result = executeSmoke(release, stage);
                    if (!result.isSuccess()) {
                        failRelease(release, stage, result.getMessage());
                        return;
                    }
                }
            }
            Date now = new Date();
            release.setStatus(ReleaseStatusEnum.DEPLOYED.getCode());
            release.setFinishedAt(now);
            release.setDuration(duration(release.getStartedAt(), now));
            release.setErrorMsg(null);
            releaseMapper.updateById(release);
            notifyRelease(release, NotifyEventEnum.RELEASE_SUCCESS, "已部署");
        } catch (Exception e) {
            log.error("Release execute failed, releaseId={}", releaseId, e);
            Release release = releaseMapper.selectById(releaseId);
            if (release != null && !ReleaseStatusEnum.CANCELED.getCode().equals(release.getStatus())) {
                failRelease(release, null, e.getMessage());
            }
        }
    }

    private StepResult executeDeploy(Release release, ReleaseStage stage) {
        Date start = new Date();
        stage.setStatus(StageStatusEnum.RUNNING.getCode());
        stage.setStartedAt(start);
        releaseStageMapper.updateById(stage);
        List<String> secrets = new ArrayList<>();
        try {
            Artifact artifact = artifactMapper.selectById(release.getArtifactId());
            if (artifact == null) {
                throw new IllegalStateException("发布制品不存在");
            }
            AppEnv env = appEnvMapper.selectById(release.getEnvId());
            if (env == null) {
                throw new IllegalStateException("发布环境不存在");
            }
            List<ReleaseDeploy> deploys = releaseDeployMapper.selectList(Wrappers.<ReleaseDeploy>lambdaQuery()
                    .eq(ReleaseDeploy::getReleaseId, release.getId()).orderByAsc(ReleaseDeploy::getId));
            if (deploys.isEmpty()) {
                throw new IllegalStateException("发布单没有部署明细");
            }
            Map<String, String> envVars = envVariableService.resolvedValues(release.getEnvId());
            secrets.addAll(envVariableService.secretValues(release.getEnvId()));
            String plugin = DeployPlugins.pluginOf(release.getDeployType());
            List<String> failed = new ArrayList<>();
            StringBuilder summary = new StringBuilder();
            int lastExitCode = 0;
            boolean aborted = false;
            for (ReleaseDeploy item : deploys) {
                if (aborted) {
                    item.setStatus(StageStatusEnum.SKIPPED.getCode());
                    item.setErrorMsg("前序部署失败，未执行");
                    item.setFinishedAt(new Date());
                    releaseDeployMapper.updateById(item);
                    continue;
                }
                StepResult result = executeOne(release, item, artifact, plugin, envVars, secrets);
                summary.append(item.getDeployName()).append('：')
                        .append(result.isSuccess() ? "成功" : "失败（" + StrUtil.toStr(result.getMessage()) + "）")
                        .append('\n');
                if (!result.isSuccess()) {
                    failed.add(item.getDeployName());
                    lastExitCode = result.getExitCode() == null ? 1 : result.getExitCode();
                    if (!FlagEnum.YES.getCode().equals(item.getContinueOnError())) {
                        aborted = true;
                    }
                }
            }
            stage.setExitCode(lastExitCode);
            stage.setTargetState(targetStates(deploys));
            if (!failed.isEmpty()) {
                StepResult result = StepResult.fail(lastExitCode, "以下部署失败：" + String.join("、", failed),
                        summary.toString());
                finishStage(stage, StageStatusEnum.FAILED, result.getMessage(), result.getLog(), secrets);
                return result;
            }
            StepResult result = StepResult.success(summary.toString());
            finishStage(stage, StageStatusEnum.SUCCESS, null, result.getLog(), secrets);
            return result;
        } catch (Exception e) {
            stage.setExitCode(1);
            StepResult result = StepResult.fail(1, e.getMessage(), null);
            finishStage(stage, StageStatusEnum.FAILED, e.getMessage(), null, secrets);
            return result;
        }
    }

    /**
     * 执行一条部署，结果落到发布部署明细
     */
    private StepResult executeOne(Release release, ReleaseDeploy item, Artifact artifact, String plugin,
                                  Map<String, String> envVars, List<String> secrets) {
        Date start = new Date();
        item.setStatus(StageStatusEnum.RUNNING.getCode());
        item.setStartedAt(start);
        releaseDeployMapper.updateById(item);
        Map<String, Object> credential = decryptCredential(item);
        credential.forEach((key, value) -> {
            if (value != null && MaskUtil.isSensitiveKey(key)) {
                secrets.add(String.valueOf(value));
            }
        });
        Map<String, Object> params = parseParams(item.getDeployParams());
        StepContext context = new StepContext();
        context.setAppId(release.getAppId());
        context.setReleaseId(release.getId());
        context.setImage(artifact.getImage());
        context.setTag(artifact.getTag());
        context.setTargetConfig(DeployConfigUtil.targetConfig(item.getHost(), item.getPort(),
                item.getUsername(), credential));
        context.setDeployParams(params);
        context.setTaskParams(params);
        context.setStrategy(release.getStrategy());
        context.setEnvVars(envVars);
        context.setSensitiveValues(secrets);
        applyScriptContext(context, item);
        StepResult result;
        try {
            StepExecutor executor = executorRegistry.get(plugin);
            result = executor.execute(context);
        } catch (Exception e) {
            result = StepResult.fail(1, e.getMessage(), null);
        }
        Date finish = new Date();
        item.setStatus(result.isSuccess() ? StageStatusEnum.SUCCESS.getCode() : StageStatusEnum.FAILED.getCode());
        item.setExitCode(result.getExitCode());
        item.setErrorMsg(result.isSuccess() ? null : result.getMessage());
        item.setLogSegment(LogUtil.truncate(LogUtil.redact(result.getLog(), secrets),
                DevopsConst.LOG_SEGMENT_MAX_BYTES));
        item.setTargetState(targetState(release, item, artifact, params));
        item.setFinishedAt(finish);
        item.setDuration(duration(start, finish));
        releaseDeployMapper.updateById(item);
        return result;
    }

    private StepResult executeSmoke(Release release, ReleaseStage stage) {
        String url = release.getSmokeUrl();
        if (StrUtil.isBlank(url)) {
            finishStage(stage, StageStatusEnum.SKIPPED, "未配置冒烟地址", null);
            return StepResult.success("skipped");
        }
        Date start = new Date();
        stage.setStatus(StageStatusEnum.RUNNING.getCode());
        stage.setStartedAt(start);
        releaseStageMapper.updateById(stage);
        StepContext context = new StepContext();
        context.setAppId(release.getAppId());
        context.setReleaseId(release.getId());
        Map<String, Object> taskParams = new HashMap<>();
        taskParams.put("url", url);
        if (release.getSmokeExpectStatus() != null) {
            taskParams.put("expectStatus", release.getSmokeExpectStatus());
        }
        context.setTaskParams(taskParams);
        StepResult result = executorRegistry.get("http-check").execute(context);
        gateService.recordSmoke(release.getId(), result.isSuccess(), result.getLog());
        stage.setExitCode(result.getExitCode());
        finishStage(stage, result.isSuccess() ? StageStatusEnum.SUCCESS : StageStatusEnum.FAILED,
                result.getMessage(), result.getLog());
        return result;
    }

    private void applyScriptContext(StepContext context, ReleaseDeploy item) {
        context.setScriptMode(item.getScriptMode());
        context.setScriptPath(item.getScriptPath());
        context.setScriptShell(item.getScriptShell());
        context.setContinueOnError(item.getContinueOnError());
        if (ScriptModeEnum.INLINE.getCode().equals(item.getScriptMode())
                && StrUtil.isNotBlank(item.getScriptCipher())) {
            try {
                context.setScript(cipherTemplate.decrypt(item.getScriptCipher()));
            } catch (Exception e) {
                throw new IllegalStateException("部署脚本解密失败");
            }
        }
    }

    private Map<String, Object> decryptCredential(ReleaseDeploy item) {
        if (StrUtil.isBlank(item.getCredentialCipher())) {
            return Map.of();
        }
        Map<String, Object> credential = JsonUtil.toBean(cipherTemplate.decrypt(item.getCredentialCipher()), Map.class);
        return credential == null ? Map.of() : credential;
    }

    /**
     * 单条部署的目标状态快照
     */
    private String targetState(Release release, ReleaseDeploy item, Artifact artifact, Map<String, Object> params) {
        Map<String, Object> state = new HashMap<>();
        state.put("deployId", item.getDeployId());
        state.put("deployName", item.getDeployName());
        state.put("host", item.getHost());
        state.put("deployType", release.getDeployType());
        state.put("image", artifact.getImage());
        state.put("tag", artifact.getTag());
        state.put("strategy", release.getStrategy());
        state.put("namespace", params.get("namespace"));
        state.put("workload", params.get("workload"));
        state.put("container", params.get("container"));
        return JsonUtil.toJson(state);
    }

    private String targetStates(List<ReleaseDeploy> deploys) {
        List<Map<String, Object>> states = new ArrayList<>();
        for (ReleaseDeploy item : deploys) {
            states.add(parseParams(item.getTargetState()));
        }
        return JsonUtil.toJson(states);
    }

    private void failRelease(Release release, ReleaseStage stage, String message) {
        Date now = new Date();
        if (stage != null) {
            finishStage(stage, StageStatusEnum.FAILED, message, stage.getLogSegment());
        }
        release.setStatus(ReleaseStatusEnum.FAILED.getCode());
        release.setErrorMsg(message);
        release.setFinishedAt(now);
        release.setDuration(duration(release.getStartedAt(), now));
        releaseMapper.updateById(release);
        // 保留现场：后续阶段保持未执行
        notifyRelease(release, NotifyEventEnum.RELEASE_FAILED, "失败");
        notifyRelease(release, NotifyEventEnum.ROLLBACK_SUGGEST, "建议回滚");
    }

    private void finishStage(ReleaseStage stage, StageStatusEnum status, String error, String log) {
        finishStage(stage, status, error, log, List.of());
    }

    private void finishStage(ReleaseStage stage, StageStatusEnum status, String error, String log,
                             List<String> secrets) {
        Date now = new Date();
        stage.setStatus(status.getCode());
        stage.setErrorMsg(error);
        stage.setLogSegment(LogUtil.truncate(LogUtil.redact(log, secrets), DevopsConst.LOG_SEGMENT_MAX_BYTES));
        stage.setFinishedAt(now);
        stage.setDuration(duration(stage.getStartedAt(), now));
        releaseStageMapper.updateById(stage);
    }

    private void notifyRelease(Release release, NotifyEventEnum event, String statusText) {
        App app = appMapper.selectById(release.getAppId());
        AppEnv env = appEnvMapper.selectById(release.getEnvId());
        Artifact artifact = artifactMapper.selectById(release.getArtifactId());
        Map<String, Object> context = new HashMap<>();
        context.put("appName", app == null ? "-" : app.getCode() + " / " + app.getName());
        context.put("pipelineName", "-");
        context.put("envType", env == null ? null : env.getType());
        context.put("envName", env == null ? "-" : env.getName());
        context.put("statusText", statusText);
        context.put("triggerAccount", release.getOperator() == null ? "-" : String.valueOf(release.getOperator()));
        context.put("duration", release.getDuration() == null ? "-" : release.getDuration() + "s");
        context.put("conclusion", artifact == null ? null : "制品 " + artifact.getTag());
        context.put("url", properties.getGatewayBaseUrl() + "/releases/" + release.getId());
        notifyService.dispatch(event, context);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseParams(String json) {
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
