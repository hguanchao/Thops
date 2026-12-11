package com.th.devops.biz.release;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.utils.JsonUtil;
import com.th.common.security.utils.CipherTemplate;
import com.th.common.core.utils.StrUtil;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.Artifact;
import com.th.devops.api.entity.DeployTarget;
import com.th.devops.api.entity.Env;
import com.th.devops.api.entity.Release;
import com.th.devops.api.entity.ReleaseStage;
import com.th.devops.api.enums.NotifyEventEnum;
import com.th.devops.api.enums.ReleaseStatusEnum;
import com.th.devops.api.enums.ScriptModeEnum;
import com.th.devops.api.enums.StageStatusEnum;
import com.th.devops.api.enums.TargetTypeEnum;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.constant.DevopsConst;
import com.th.devops.biz.executor.ExecutorRegistry;
import com.th.devops.biz.executor.StepContext;
import com.th.devops.biz.executor.StepExecutor;
import com.th.devops.biz.executor.StepResult;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.ArtifactMapper;
import com.th.devops.biz.mapper.DeployTargetMapper;
import com.th.devops.biz.mapper.EnvMapper;
import com.th.devops.biz.mapper.ReleaseMapper;
import com.th.devops.biz.mapper.ReleaseStageMapper;
import com.th.devops.biz.service.IDeployTargetService;
import com.th.devops.biz.service.IEnvVariableService;
import com.th.devops.biz.service.IGateService;
import com.th.devops.biz.service.INotifyService;
import com.th.devops.biz.util.LogUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;

/**
 * 发布编排：部署 → 冒烟，失败保留现场
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReleaseOrchestrator {

    private final ReleaseMapper releaseMapper;
    private final ReleaseStageMapper releaseStageMapper;
    private final AppMapper appMapper;
    private final EnvMapper envMapper;
    private final AppEnvMapper appEnvMapper;
    private final ArtifactMapper artifactMapper;
    private final DeployTargetMapper deployTargetMapper;
    private final IDeployTargetService deployTargetService;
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
        try {
            Artifact artifact = artifactMapper.selectById(release.getArtifactId());
            if (artifact == null) {
                throw new IllegalStateException("发布制品不存在");
            }
            AppEnv appEnv = appEnvMapper.selectOne(Wrappers.<AppEnv>lambdaQuery()
                    .eq(AppEnv::getAppId, release.getAppId()).eq(AppEnv::getEnvId, release.getEnvId()));
            if (appEnv == null) {
                throw new IllegalStateException("应用环境绑定不存在");
            }
            DeployTarget target = appEnv.getTargetId() == null ? null
                    : deployTargetMapper.selectById(appEnv.getTargetId());
            if (target == null) {
                target = deployTargetMapper.selectOne(Wrappers.<DeployTarget>lambdaQuery()
                        .eq(DeployTarget::getEnvId, release.getEnvId())
                        .orderByAsc(DeployTarget::getCreateTime).last("limit 1"));
            }
            if (target == null) {
                throw new IllegalStateException("环境未配置部署目标");
            }
            Map<String, Object> config = deployTargetService.decryptConfig(target);
            Map<String, Object> params = StrUtil.isNotBlank(release.getDeployParams())
                    ? parseParams(release.getDeployParams()) : parseParams(appEnv.getDeployParams());
            StepContext context = new StepContext();
            context.setAppId(release.getAppId());
            context.setReleaseId(release.getId());
            context.setImage(artifact.getImage());
            context.setTag(artifact.getTag());
            context.setTargetConfig(config);
            context.setDeployParams(params);
            context.setTaskParams(params);
            context.setStrategy(release.getStrategy());
            context.setEnvVars(envVariableService.resolvedValues(release.getEnvId()));
            context.setSensitiveValues(envVariableService.secretValues(release.getEnvId()));
            applyScriptContext(context, release);
            StepExecutor executor = executorRegistry.get(pluginOf(target.getType()));
            StepResult result = executor.execute(context);
            stage.setExitCode(result.getExitCode());
            stage.setTargetState(targetState(release, artifact, target, params));
            List<String> secrets = new java.util.ArrayList<>(sensitiveValues(params));
            secrets.addAll(context.getSensitiveValues());
            finishStage(stage, result.isSuccess() ? StageStatusEnum.SUCCESS : StageStatusEnum.FAILED,
                    result.getMessage(), result.getLog(), secrets);
            return result;
        } catch (Exception e) {
            stage.setExitCode(1);
            StepResult result = StepResult.fail(1, e.getMessage(), null);
            finishStage(stage, StageStatusEnum.FAILED, e.getMessage(), null);
            return result;
        }
    }

    private StepResult executeSmoke(Release release, ReleaseStage stage) {
        Map<String, Object> params = parseParams(release.getDeployParams());
        String url = params.get("smokeUrl") == null ? null : String.valueOf(params.get("smokeUrl"));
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
        if (params.get("smokeExpectStatus") != null) {
            taskParams.put("expectStatus", params.get("smokeExpectStatus"));
        }
        context.setTaskParams(taskParams);
        StepResult result = executorRegistry.get("http-check").execute(context);
        gateService.recordSmoke(release.getId(), result.isSuccess(), result.getLog());
        stage.setExitCode(result.getExitCode());
        finishStage(stage, result.isSuccess() ? StageStatusEnum.SUCCESS : StageStatusEnum.FAILED,
                result.getMessage(), result.getLog());
        return result;
    }

    /**
     * 目标状态快照：记录实际部署目标与镜像，便于失败现场核对
     */
    private void applyScriptContext(StepContext context, Release release) {
        context.setScriptMode(release.getDeployScriptMode());
        context.setScriptPath(release.getDeployScriptPath());
        context.setScriptShell(release.getDeployScriptShell());
        context.setContinueOnError(release.getContinueOnError());
        if (ScriptModeEnum.INLINE.getCode().equals(release.getDeployScriptMode())
                && StrUtil.isNotBlank(release.getDeployScriptCipher())) {
            try {
                context.setScript(cipherTemplate.decrypt(release.getDeployScriptCipher()));
            } catch (Exception e) {
                throw new IllegalStateException("部署脚本解密失败");
            }
        }
    }

    private String targetState(Release release, Artifact artifact, DeployTarget target, Map<String, Object> params) {
        Map<String, Object> state = new HashMap<>();
        state.put("appId", release.getAppId());
        state.put("envId", release.getEnvId());
        state.put("targetId", target.getId());
        state.put("targetType", target.getType());
        state.put("image", artifact.getImage());
        state.put("tag", artifact.getTag());
        state.put("strategy", release.getStrategy());
        state.put("namespace", params.get("namespace"));
        state.put("workload", params.get("workload"));
        state.put("container", params.get("container"));
        return JsonUtil.toJson(state);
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
        finishStage(stage, status, error, log, java.util.List.of());
    }

    private void finishStage(ReleaseStage stage, StageStatusEnum status, String error, String log,
                             java.util.List<String> secrets) {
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
        Env env = envMapper.selectById(release.getEnvId());
        Artifact artifact = artifactMapper.selectById(release.getArtifactId());
        Map<String, Object> context = new HashMap<>();
        context.put("appName", app == null ? "-" : app.getCode() + " / " + app.getName());
        context.put("pipelineName", "-");
        context.put("envId", release.getEnvId());
        context.put("envName", env == null ? "-" : env.getName());
        context.put("statusText", statusText);
        context.put("triggerAccount", release.getOperator() == null ? "-" : String.valueOf(release.getOperator()));
        context.put("duration", release.getDuration() == null ? "-" : release.getDuration() + "s");
        context.put("conclusion", artifact == null ? null : "制品 " + artifact.getTag());
        context.put("url", properties.getGatewayBaseUrl() + "/releases/" + release.getId());
        notifyService.dispatch(event, context);
    }

    private java.util.List<String> sensitiveValues(Map<String, Object> params) {
        java.util.List<String> values = new java.util.ArrayList<>();
        params.forEach((key, value) -> {
            if (com.th.devops.biz.util.MaskUtil.isSensitiveKey(key) && value != null) {
                values.add(String.valueOf(value));
            }
        });
        return values;
    }

    private String pluginOf(Integer targetType) {
        TargetTypeEnum type = TargetTypeEnum.of(targetType);
        if (type == null) {
            throw new IllegalStateException("部署目标类型不合法");
        }
        return switch (type) {
            case SSH -> "ssh-deploy";
            case DOCKER -> "docker-deploy";
            case K8S -> "k8s-deploy";
        };
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseParams(String json) {
        if (StrUtil.isBlank(json)) {
            return new HashMap<>();
        }
        Map<String, Object> map = com.th.common.core.utils.JsonUtil.toBean(json, Map.class);
        return map == null ? new HashMap<>() : map;
    }

    private Integer duration(Date start, Date end) {
        if (start == null || end == null) {
            return null;
        }
        return (int) Math.max(0, (end.getTime() - start.getTime()) / 1000);
    }
}
