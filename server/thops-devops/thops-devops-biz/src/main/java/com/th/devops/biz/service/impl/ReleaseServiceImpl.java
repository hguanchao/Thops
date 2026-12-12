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
import com.th.devops.api.dto.ApprovalHandleDTO;
import com.th.devops.api.dto.ReleaseSubmitDTO;
import com.th.devops.api.dto.query.ReleaseQuery;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.AppDeploy;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.Approval;
import com.th.devops.api.entity.Artifact;
import com.th.devops.api.entity.GateResult;
import com.th.devops.api.entity.Release;
import com.th.devops.api.entity.ReleaseDeploy;
import com.th.devops.api.entity.Run;
import com.th.devops.api.entity.ReleaseStage;
import com.th.devops.api.enums.ApprovalStatusEnum;
import com.th.devops.api.enums.ApprovalTypeEnum;
import com.th.devops.api.enums.EnvTypeEnum;
import com.th.devops.api.enums.FlagEnum;
import com.th.devops.api.enums.GateMetricEnum;
import com.th.devops.api.enums.NotifyEventEnum;
import com.th.devops.api.enums.ReleaseStatusEnum;
import com.th.devops.api.enums.ReleaseStrategyEnum;
import com.th.devops.api.enums.ReleaseTypeEnum;
import com.th.devops.api.enums.StageStatusEnum;
import com.th.devops.api.vo.ApprovalVO;
import com.th.devops.api.vo.ArtifactVO;
import com.th.devops.api.vo.GateResultVO;
import com.th.devops.api.vo.ReleaseDetailVO;
import com.th.devops.api.vo.ReleaseDeployVO;
import com.th.devops.api.vo.ReleaseStageVO;
import com.th.devops.api.vo.ReleaseVO;
import com.th.devops.biz.approval.ApprovalResolvedEvent;
import com.th.devops.biz.constant.DevopsError;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.ApprovalMapper;
import com.th.devops.biz.mapper.ArtifactMapper;
import com.th.devops.biz.mapper.GateResultMapper;
import com.th.devops.biz.mapper.ReleaseDeployMapper;
import com.th.devops.biz.mapper.ReleaseMapper;
import com.th.devops.biz.mapper.ReleaseStageMapper;
import com.th.devops.biz.release.ReleaseOrchestrator;
import com.th.devops.biz.service.IAppDeployService;
import com.th.devops.biz.service.IApprovalService;
import com.th.devops.biz.service.IGateService;
import com.th.devops.biz.service.INotifyService;
import com.th.devops.biz.service.IPipelineService;
import com.th.devops.biz.service.IReleaseService;
import com.th.devops.biz.util.CallbackTimeUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 发布服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReleaseServiceImpl implements IReleaseService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final ReleaseMapper releaseMapper;
    private final ReleaseStageMapper releaseStageMapper;
    private final ReleaseDeployMapper releaseDeployMapper;
    private final AppMapper appMapper;
    private final AppEnvMapper appEnvMapper;
    private final ArtifactMapper artifactMapper;
    private final ApprovalMapper approvalMapper;
    private final GateResultMapper gateResultMapper;
    private final IGateService gateService;
    private final IAppDeployService appDeployService;
    private final IApprovalService approvalService;
    private final IPipelineService pipelineService;
    private final ReleaseOrchestrator orchestrator;
    private final INotifyService notifyService;
    private final com.th.devops.biz.config.DevopsProperties properties;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submit(ReleaseSubmitDTO body) {
        App app = appMapper.selectById(body.getAppId());
        if (app == null) {
            throw new ServiceException("应用不存在");
        }
        AppEnv env = appEnvMapper.selectById(body.getEnvId());
        if (env == null) {
            throw new ServiceException("环境不存在");
        }
        if (!app.getId().equals(env.getAppId())) {
            throw new ServiceException("环境不属于该应用");
        }
        Artifact artifact = artifactMapper.selectById(body.getArtifactId());
        if (artifact == null || !app.getId().equals(artifact.getAppId())) {
            throw new ServiceException("制品不属于该应用");
        }
        if (EnvTypeEnum.PROD.getCode().equals(env.getType())
                && !FlagEnum.YES.getCode().equals(artifact.getPromoted())) {
            throw new ServiceException(DevopsError.ARTIFACT_NOT_PROMOTED, "生产发布只能选择已晋级制品");
        }
        List<AppDeploy> deploys = appDeployService.listByAppEnv(app.getId(), env.getId());
        if (deploys.isEmpty()) {
            throw new ServiceException("环境未配置部署");
        }
        checkWindow(env);
        Release release = new Release();
        release.setAppId(app.getId());
        release.setEnvId(env.getId());
        release.setArtifactId(artifact.getId());
        release.setType(ReleaseTypeEnum.RELEASE.getCode());
        release.setStatus(ReleaseStatusEnum.APPROVED.getCode());
        Integer strategy = body.getStrategy() == null ? ReleaseStrategyEnum.ROLLING.getCode() : body.getStrategy();
        if (ReleaseStrategyEnum.of(strategy) == null) {
            throw new ServiceException("发布策略不合法");
        }
        release.setStrategy(strategy);
        release.setChangeDesc(body.getChangeDesc());
        release.setOperator(AuthUtil.getUserId());
        release.setDeployType(env.getDeployType());
        release.setSmokeUrl(env.getSmokeUrl());
        release.setSmokeExpectStatus(env.getSmokeExpectStatus());
        releaseMapper.insert(release);
        createDeploys(release, deploys);
        createStages(release);
        // 生产发布必须有 staging 通过的门禁结果
        boolean gateFailed = false;
        String gateError = null;
        if (EnvTypeEnum.PROD.getCode().equals(env.getType())
                && !gateService.hasPassedStagingGate(app.getId(), artifact.getId())) {
            gateFailed = true;
            gateError = "staging 环境尚无通过的门禁记录";
        }
        List<GateResult> gateResults = gateService.evaluateRelease(release, env);
        if (gateResults.stream().anyMatch(item -> FlagEnum.NO.getCode().equals(item.getPassed()))) {
            gateFailed = true;
            gateError = "发布门禁指标未达标";
        }
        boolean requireApproval = FlagEnum.YES.getCode().equals(env.getRequireApproval());
        if (gateFailed) {
            release.setStatus(ReleaseStatusEnum.REJECTED.getCode());
            release.setErrorMsg(gateError);
            releaseMapper.updateById(release);
            updateStageStatus(release.getId(), "approval", StageStatusEnum.FAILED, gateError);
            return release.getId();
        }
        if (requireApproval) {
            release.setStatus(ReleaseStatusEnum.PENDING_APPROVAL.getCode());
            releaseMapper.updateById(release);
            updateStageStatus(release.getId(), "approval", StageStatusEnum.RUNNING, null);
            approvalService.createForRelease(release, env);
        } else {
            updateStageStatus(release.getId(), "approval", StageStatusEnum.SKIPPED, null);
            startAfterCommit(release.getId());
        }
        return release.getId();
    }

    /**
     * 流水线生产发布阶段生成发布单
     *
     * <p>流水线已通过「准入」阶段，此处不再重复校验晋级制品与 staging 门禁；
     * 发布单仍沿用 M6 的环境审批、部署、回滚与发布门禁流程。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createFromRun(Run run, Long envId, Artifact artifact, String changeDesc) {
        App app = appMapper.selectById(run.getAppId());
        if (app == null) {
            throw new ServiceException("应用不存在");
        }
        IPipelineService.PipelineVersionDefinition versionDefinition =
                pipelineService.getDefinition(run.getPipelineId(), run.getVersion());
        if (!versionDefinition.locked()) {
            throw new ServiceException("生产发布必须使用锁定版本");
        }
        if (artifact == null || !app.getId().equals(artifact.getAppId())) {
            throw new ServiceException("运行制品不存在或不属于该应用");
        }
        boolean admitted = approvalMapper.selectCount(Wrappers.<Approval>lambdaQuery()
                .eq(Approval::getRunId, run.getId())
                .eq(Approval::getType, ApprovalTypeEnum.RUN.getCode())
                .eq(Approval::getStatus, ApprovalStatusEnum.APPROVED.getCode())) > 0;
        if (!admitted) {
            if (!FlagEnum.YES.getCode().equals(artifact.getPromoted())) {
                throw new ServiceException(DevopsError.ARTIFACT_NOT_PROMOTED,
                        "流水线未经过准入审批时，生产发布只能选择已晋级制品");
            }
            if (!gateService.hasPassedStagingGate(app.getId(), artifact.getId())) {
                throw new ServiceException("staging 环境尚无通过的门禁记录");
            }
        }
        AppEnv env = appEnvMapper.selectById(envId);
        if (env == null) {
            throw new ServiceException("发布环境不存在");
        }
        if (!app.getId().equals(env.getAppId())) {
            throw new ServiceException("环境不属于该应用");
        }
        if (!EnvTypeEnum.PROD.getCode().equals(env.getType())) {
            throw new ServiceException("生产发布阶段只能绑定生产环境");
        }
        List<AppDeploy> deploys = appDeployService.listByAppEnv(app.getId(), env.getId());
        if (deploys.isEmpty()) {
            throw new ServiceException("环境未配置部署");
        }
        checkWindow(env);
        Release release = new Release();
        release.setAppId(app.getId());
        release.setEnvId(envId);
        release.setArtifactId(artifact.getId());
        release.setType(ReleaseTypeEnum.RELEASE.getCode());
        release.setStatus(ReleaseStatusEnum.APPROVED.getCode());
        release.setStrategy(1);
        release.setChangeDesc(StrUtil.isBlank(changeDesc) ? "流水线生产发布" : changeDesc);
        release.setOperator(run.getTriggerUser());
        release.setDeployType(env.getDeployType());
        release.setSmokeUrl(env.getSmokeUrl());
        release.setSmokeExpectStatus(env.getSmokeExpectStatus());
        releaseMapper.insert(release);
        createDeploys(release, deploys);
        createStages(release);
        if (gateService.evaluateRelease(release, env).stream()
                .anyMatch(item -> FlagEnum.NO.getCode().equals(item.getPassed()))) {
            throw new ServiceException("发布门禁指标未达标");
        }
        boolean requireApproval = FlagEnum.YES.getCode().equals(env.getRequireApproval());
        if (requireApproval) {
            release.setStatus(ReleaseStatusEnum.PENDING_APPROVAL.getCode());
            releaseMapper.updateById(release);
            updateStageStatus(release.getId(), "approval", StageStatusEnum.RUNNING, null);
            approvalService.createForRelease(release, env);
        } else {
            updateStageStatus(release.getId(), "approval", StageStatusEnum.SKIPPED, null);
            startAfterCommit(release.getId());
        }
        return release.getId();
    }

    @Override
    public boolean approve(Long approvalId, String comment) {
        ApprovalHandleDTO dto = new ApprovalHandleDTO();
        dto.setId(approvalId);
        dto.setAction("approve");
        dto.setComment(comment);
        return approvalService.handle(dto).success();
    }

    @Override
    public boolean reject(Long approvalId, String comment) {
        ApprovalHandleDTO dto = new ApprovalHandleDTO();
        dto.setId(approvalId);
        dto.setAction("reject");
        dto.setComment(comment);
        return approvalService.handle(dto).success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long rollback(Long releaseId, String comment) {
        Release current = releaseMapper.selectById(releaseId);
        if (current == null) {
            throw new ServiceException("发布单不存在");
        }
        if (!ReleaseStatusEnum.DEPLOYED.getCode().equals(current.getStatus())) {
            throw new ServiceException("仅已部署成功的发布可回滚");
        }
        Release previous = releaseMapper.selectList(Wrappers.<Release>lambdaQuery()
                        .eq(Release::getAppId, current.getAppId())
                        .eq(Release::getEnvId, current.getEnvId())
                        .eq(Release::getStatus, ReleaseStatusEnum.DEPLOYED.getCode())
                        .ne(Release::getId, current.getId())
                        .lt(Release::getCreateTime, current.getCreateTime())
                        .orderByDesc(Release::getCreateTime))
                .stream().findFirst().orElse(null);
        if (previous == null) {
            throw new ServiceException("未找到该环境上一成功版本，无法回滚");
        }
        List<ReleaseDeploy> previousDeploys = releaseDeployMapper.selectList(
                Wrappers.<ReleaseDeploy>lambdaQuery()
                        .eq(ReleaseDeploy::getReleaseId, previous.getId())
                        .orderByAsc(ReleaseDeploy::getId));
        if (previousDeploys.isEmpty()) {
            throw new ServiceException("上一版本没有部署记录，无法回滚");
        }
        Release release = new Release();
        release.setAppId(current.getAppId());
        release.setEnvId(current.getEnvId());
        release.setArtifactId(previous.getArtifactId());
        release.setType(ReleaseTypeEnum.ROLLBACK.getCode());
        release.setStatus(ReleaseStatusEnum.APPROVED.getCode());
        release.setStrategy(previous.getStrategy());
        release.setChangeDesc(StrUtil.isBlank(comment) ? "回滚到 " + previous.getId() : comment);
        release.setOperator(AuthUtil.getUserId());
        release.setDeployType(previous.getDeployType());
        release.setSmokeUrl(previous.getSmokeUrl());
        release.setSmokeExpectStatus(previous.getSmokeExpectStatus());
        release.setRollbackFrom(current.getId());
        releaseMapper.insert(release);
        copyDeploys(release, previousDeploys);
        createStages(release);
        updateStageStatus(release.getId(), "approval", StageStatusEnum.SKIPPED, null);
        current.setStatus(ReleaseStatusEnum.ROLLED_BACK.getCode());
        releaseMapper.updateById(current);
        startAfterCommit(release.getId());
        return release.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean cancel(Long releaseId) {
        Release release = releaseMapper.selectById(releaseId);
        if (release == null) {
            throw new ServiceException("发布单不存在");
        }
        if (ReleaseStatusEnum.DEPLOYED.getCode().equals(release.getStatus())) {
            throw new ServiceException("已部署的发布请使用回滚");
        }
        release.setStatus(ReleaseStatusEnum.CANCELED.getCode());
        releaseMapper.updateById(release);
        releaseStageMapper.update(null, Wrappers.<ReleaseStage>lambdaUpdate()
                .eq(ReleaseStage::getReleaseId, releaseId)
                .in(ReleaseStage::getStatus, StageStatusEnum.PENDING.getCode(), StageStatusEnum.RUNNING.getCode())
                .set(ReleaseStage::getStatus, StageStatusEnum.CANCELED.getCode())
                .set(ReleaseStage::getFinishedAt, new Date()));
        releaseDeployMapper.update(null, Wrappers.<ReleaseDeploy>lambdaUpdate()
                .eq(ReleaseDeploy::getReleaseId, releaseId)
                .in(ReleaseDeploy::getStatus, StageStatusEnum.PENDING.getCode(), StageStatusEnum.RUNNING.getCode())
                .set(ReleaseDeploy::getStatus, StageStatusEnum.CANCELED.getCode())
                .set(ReleaseDeploy::getFinishedAt, new Date()));
        return true;
    }

    @Override
    public IPage<ReleaseVO> pageList(ReleaseQuery body) {
        IPage<Release> page = releaseMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(body.getCurrent(), body.getSize()),
                Wrappers.<Release>lambdaQuery()
                        .eq(ObjUtil.isNotEmpty(body.getAppId()), Release::getAppId, body.getAppId())
                        .eq(ObjUtil.isNotEmpty(body.getEnvId()), Release::getEnvId, body.getEnvId())
                        .eq(ObjUtil.isNotEmpty(body.getStatus()), Release::getStatus, body.getStatus())
                        .eq(ObjUtil.isNotEmpty(body.getType()), Release::getType, body.getType())
                        .ge(StrUtil.isNotBlank(body.getStartTime()), Release::getCreateTime,
                                CallbackTimeUtil.parse(body.getStartTime()))
                        .le(StrUtil.isNotBlank(body.getEndTime()), Release::getCreateTime,
                                CallbackTimeUtil.parse(body.getEndTime()))
                        .orderByDesc(Release::getCreateTime));
        IPage<ReleaseVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        if (CollUtil.isEmpty(page.getRecords())) {
            result.setRecords(List.of());
            return result;
        }
        Map<Long, App> apps = appMapper.selectBatchIds(page.getRecords().stream()
                        .map(Release::getAppId).distinct().toList())
                .stream().collect(Collectors.toMap(App::getId, Function.identity()));
        Map<Long, AppEnv> envs = appEnvMapper.selectBatchIds(page.getRecords().stream()
                        .map(Release::getEnvId).distinct().toList())
                .stream().collect(Collectors.toMap(AppEnv::getId, Function.identity()));
        Map<Long, Artifact> artifacts = artifactMapper.selectBatchIds(page.getRecords().stream()
                        .map(Release::getArtifactId).distinct().toList())
                .stream().collect(Collectors.toMap(Artifact::getId, Function.identity()));
        result.setRecords(page.getRecords().stream().map(item -> toVO(item, apps, envs, artifacts)).toList());
        return result;
    }

    @Override
    public ReleaseDetailVO detail(Long id) {
        Release release = releaseMapper.selectById(id);
        if (release == null) {
            throw new ServiceException("发布单不存在");
        }
        ReleaseDetailVO vo = BeanUtil.copy(release, ReleaseDetailVO.class);
        App app = appMapper.selectById(release.getAppId());
        if (app != null) {
            vo.setAppCode(app.getCode());
            vo.setAppName(app.getName());
        }
        AppEnv env = appEnvMapper.selectById(release.getEnvId());
        if (env != null) {
            vo.setEnvCode(env.getCode());
            vo.setEnvName(env.getName());
        }
        Artifact artifact = artifactMapper.selectById(release.getArtifactId());
        if (artifact != null) {
            vo.setArtifactTag(artifact.getTag());
            vo.setArtifact(BeanUtil.copy(artifact, ArtifactVO.class));
        }
        vo.setDeploys(releaseDeployMapper.selectList(Wrappers.<ReleaseDeploy>lambdaQuery()
                        .eq(ReleaseDeploy::getReleaseId, id).orderByAsc(ReleaseDeploy::getId))
                .stream().map(item -> BeanUtil.copy(item, ReleaseDeployVO.class)).toList());
        List<ReleaseStage> stages = releaseStageMapper.selectList(Wrappers.<ReleaseStage>lambdaQuery()
                .eq(ReleaseStage::getReleaseId, id).orderByAsc(ReleaseStage::getOrderNum));
        vo.setStages(stages.stream().map(item -> BeanUtil.copy(item, ReleaseStageVO.class)).toList());
        vo.setApprovals(approvalMapper.selectList(Wrappers.<Approval>lambdaQuery()
                        .eq(Approval::getReleaseId, id).orderByAsc(Approval::getLevel))
                .stream().map(this::toApprovalVO).toList());
        vo.setGates(gateResultMapper.selectList(Wrappers.<GateResult>lambdaQuery()
                        .eq(GateResult::getReleaseId, id).orderByAsc(GateResult::getCreateTime))
                .stream().map(this::toGateVO).toList());
        Release rollbackTo = releaseMapper.selectOne(Wrappers.<Release>lambdaQuery()
                .eq(Release::getRollbackFrom, id).orderByDesc(Release::getCreateTime).last("limit 1"));
        if (rollbackTo != null) {
            vo.setRollbackTo(rollbackTo.getId());
        }
        return vo;
    }

    @Override
    public void startExecution(Long releaseId) {
        orchestrator.start(releaseId);
    }

    /**
     * 审批结果驱动发布状态
     *
     * @param event 审批事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onApprovalResolved(ApprovalResolvedEvent event) {
        if (event.releaseId() == null) {
            return;
        }
        Release release = releaseMapper.selectById(event.releaseId());
        if (release == null) {
            return;
        }
        if (ApprovalTypeEnum.EXEMPT.getCode().equals(event.type())) {
            if (ApprovalStatusEnum.APPROVED.equals(event.status())) {
                gateService.grantExempt(release.getId(), event.metric());
                if (!gateService.releaseGatePassed(release.getId())) {
                    release.setStatus(ReleaseStatusEnum.REJECTED.getCode());
                    release.setErrorMsg("仍有门禁项未通过，请继续申请豁免");
                    releaseMapper.updateById(release);
                    return;
                }
                release.setErrorMsg(null);
                AppEnv env = appEnvMapper.selectById(release.getEnvId());
                if (env != null && FlagEnum.YES.getCode().equals(env.getRequireApproval())) {
                    release.setStatus(ReleaseStatusEnum.PENDING_APPROVAL.getCode());
                    releaseMapper.updateById(release);
                    updateStageStatus(release.getId(), "approval", StageStatusEnum.RUNNING, null);
                    approvalService.createForRelease(release, env);
                } else {
                    release.setStatus(ReleaseStatusEnum.APPROVED.getCode());
                    releaseMapper.updateById(release);
                    updateStageStatus(release.getId(), "approval", StageStatusEnum.SKIPPED, null);
                    startExecution(release.getId());
                }
            }
            return;
        }
        if (!ApprovalTypeEnum.RELEASE.getCode().equals(event.type())) {
            return;
        }
        if (ApprovalStatusEnum.APPROVED.equals(event.status())) {
            release.setStatus(ReleaseStatusEnum.APPROVED.getCode());
            releaseMapper.updateById(release);
            updateStageStatus(release.getId(), "approval", StageStatusEnum.SUCCESS, null);
            startExecution(release.getId());
        } else {
            release.setStatus(ApprovalStatusEnum.EXPIRED.equals(event.status())
                    ? ReleaseStatusEnum.EXPIRED.getCode() : ReleaseStatusEnum.REJECTED.getCode());
            release.setErrorMsg("审批未通过：" + StrUtil.toStr(event.comment()));
            releaseMapper.updateById(release);
            updateStageStatus(release.getId(), "approval", StageStatusEnum.FAILED,
                    StrUtil.toStr(event.comment()));
            notifyRelease(release, NotifyEventEnum.RELEASE_FAILED, "审批未通过");
        }
    }

    private void createStages(Release release) {
        createStage(release.getId(), "approval", "审批", 1, StageStatusEnum.PENDING);
        createStage(release.getId(), "deploy", "部署", 2, StageStatusEnum.PENDING);
        createStage(release.getId(), "smoke", "冒烟", 3, StageStatusEnum.PENDING);
    }

    private void createDeploys(Release release, List<AppDeploy> deploys) {
        for (AppDeploy deploy : deploys) {
            ReleaseDeploy item = new ReleaseDeploy();
            item.setReleaseId(release.getId());
            item.setDeployId(deploy.getId());
            item.setDeployName(deploy.getName());
            item.setHost(deploy.getHost());
            item.setPort(deploy.getPort());
            item.setUsername(deploy.getUsername());
            item.setCredentialCipher(deploy.getCredentialCipher());
            item.setDeployParams(deploy.getDeployParams());
            item.setScriptMode(deploy.getScriptMode());
            item.setScriptPath(deploy.getScriptPath());
            item.setScriptCipher(deploy.getScriptCipher());
            item.setScriptShell(deploy.getScriptShell());
            item.setContinueOnError(deploy.getContinueOnError());
            item.setStatus(StageStatusEnum.PENDING.getCode());
            releaseDeployMapper.insert(item);
        }
    }

    private void copyDeploys(Release release, List<ReleaseDeploy> sources) {
        for (ReleaseDeploy source : sources) {
            ReleaseDeploy item = new ReleaseDeploy();
            item.setReleaseId(release.getId());
            item.setDeployId(source.getDeployId());
            item.setDeployName(source.getDeployName());
            item.setHost(source.getHost());
            item.setPort(source.getPort());
            item.setUsername(source.getUsername());
            item.setCredentialCipher(source.getCredentialCipher());
            item.setDeployParams(source.getDeployParams());
            item.setScriptMode(source.getScriptMode());
            item.setScriptPath(source.getScriptPath());
            item.setScriptCipher(source.getScriptCipher());
            item.setScriptShell(source.getScriptShell());
            item.setContinueOnError(source.getContinueOnError());
            item.setStatus(StageStatusEnum.PENDING.getCode());
            releaseDeployMapper.insert(item);
        }
    }

    private void createStage(Long releaseId, String key, String name, int order, StageStatusEnum status) {
        ReleaseStage stage = new ReleaseStage();
        stage.setReleaseId(releaseId);
        stage.setStageKey(key);
        stage.setStageName(name);
        stage.setOrderNum(order);
        stage.setStatus(status.getCode());
        releaseStageMapper.insert(stage);
    }

    private void updateStageStatus(Long releaseId, String key, StageStatusEnum status, String error) {
        ReleaseStage stage = releaseStageMapper.selectOne(Wrappers.<ReleaseStage>lambdaQuery()
                .eq(ReleaseStage::getReleaseId, releaseId).eq(ReleaseStage::getStageKey, key).last("limit 1"));
        if (stage == null) {
            return;
        }
        stage.setStatus(status.getCode());
        stage.setErrorMsg(error);
        if (status == StageStatusEnum.SUCCESS || status == StageStatusEnum.FAILED
                || status == StageStatusEnum.SKIPPED || status == StageStatusEnum.CANCELED) {
            stage.setFinishedAt(new Date());
        }
        releaseStageMapper.updateById(stage);
    }

    private void startAfterCommit(Long releaseId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    orchestrator.start(releaseId);
                }
            });
        } else {
            orchestrator.start(releaseId);
        }
    }

    private void checkWindow(AppEnv env) {
        if (StrUtil.isBlank(env.getReleaseWindow())) {
            return;
        }
        String[] parts = env.getReleaseWindow().split("-");
        if (parts.length != 2) {
            return;
        }
        LocalTime now = LocalTime.now();
        LocalTime start = LocalTime.parse(parts[0], TIME_FORMATTER);
        LocalTime end = LocalTime.parse(parts[1], TIME_FORMATTER);
        boolean inside = start.isAfter(end)
                ? now.isAfter(start) || now.isBefore(end) : !now.isBefore(start) && !now.isAfter(end);
        if (!inside) {
            throw new ServiceException("当前不在环境发布窗口内：" + env.getReleaseWindow());
        }
    }

    private void notifyRelease(Release release, NotifyEventEnum event, String statusText) {
        App app = appMapper.selectById(release.getAppId());
        AppEnv env = appEnvMapper.selectById(release.getEnvId());
        Map<String, Object> context = new HashMap<>();
        context.put("appName", app == null ? "-" : app.getCode() + " / " + app.getName());
        context.put("envType", env == null ? null : env.getType());
        context.put("envName", env == null ? "-" : env.getName());
        context.put("statusText", statusText);
        context.put("url", properties.getGatewayBaseUrl() + "/releases/" + release.getId());
        if (release.getDuration() != null) {
            context.put("duration", release.getDuration() + "s");
        }
        notifyService.dispatch(event, context);
    }

    private ReleaseVO toVO(Release release, Map<Long, App> apps, Map<Long, AppEnv> envs,
                           Map<Long, Artifact> artifacts) {
        ReleaseVO vo = BeanUtil.copy(release, ReleaseVO.class);
        App app = apps.get(release.getAppId());
        if (app != null) {
            vo.setAppCode(app.getCode());
            vo.setAppName(app.getName());
        }
        AppEnv env = envs.get(release.getEnvId());
        if (env != null) {
            vo.setEnvCode(env.getCode());
            vo.setEnvName(env.getName());
        }
        Artifact artifact = artifacts.get(release.getArtifactId());
        if (artifact != null) {
            vo.setArtifactTag(artifact.getTag());
        }
        return vo;
    }

    private ApprovalVO toApprovalVO(Approval approval) {
        return BeanUtil.copy(approval, ApprovalVO.class);
    }

    private GateResultVO toGateVO(GateResult result) {
        return BeanUtil.copy(result, GateResultVO.class);
    }
}
