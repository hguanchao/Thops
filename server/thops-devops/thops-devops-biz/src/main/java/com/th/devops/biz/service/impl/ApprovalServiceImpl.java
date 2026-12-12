package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.AuthException;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.http.HttpStatus;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.CryptoUtil;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.security.model.AuthUser;
import com.th.common.security.utils.AuthUtil;
import com.th.devops.api.dto.ApprovalHandleDTO;
import com.th.devops.api.dto.env.ApproverConfig;
import com.th.devops.api.dto.query.ApprovalQuery;
import com.th.devops.api.entity.AppMember;
import com.th.devops.api.entity.Approval;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.Release;
import com.th.devops.api.entity.Run;
import com.th.devops.api.entity.RunStage;
import com.th.devops.api.enums.ApprovalChannelEnum;
import com.th.devops.api.enums.ApprovalStatusEnum;
import com.th.devops.api.enums.ApprovalTypeEnum;
import com.th.devops.api.enums.NotifyEventEnum;
import com.th.devops.api.vo.ApprovalVO;
import com.th.devops.biz.approval.ApprovalCardSender;
import com.th.devops.biz.approval.ApprovalHandleResult;
import com.th.devops.biz.approval.ApprovalResolvedEvent;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.constant.DevopsConst;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.AppMemberMapper;
import com.th.devops.biz.mapper.ApprovalMapper;
import com.th.devops.biz.service.IApprovalService;
import com.th.devops.biz.service.INotifyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 审批服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApprovalServiceImpl implements IApprovalService {

    private final ApprovalMapper approvalMapper;
    private final AppMemberMapper appMemberMapper;
    private final ApprovalCardSender cardSender;
    private final ApplicationEventPublisher eventPublisher;
    private final INotifyService notifyService;
    private final AuditService auditService;
    private final DevopsProperties properties;
    private final com.th.devops.biz.mapper.AppEnvMapper appEnvMapper;
    private final com.th.system.api.feign.ISystemFeign systemFeign;

    @Override
    public void createForRelease(Release release, AppEnv env) {
        List<ApproverConfig> configs = resolveConfigs(env == null ? null : env.getApproverConfig(),
                release.getAppId());
        int total = Math.max(configs.size(), 1);
        createLevel(release.getId(), null, null, env == null ? release.getEnvId() : env.getId(),
                ApprovalTypeEnum.RELEASE.getCode(), 1, total, configs);
    }

    @Override
    public void createForRun(Run run, RunStage stage, Long envId) {
        // 运行内审批沿用环境审批人配置；准入阶段优先取生产发布阶段的环境
        AppEnv env = envId == null ? null : appEnvMapper.selectById(envId);
        List<ApproverConfig> configs = resolveConfigs(env == null ? null : env.getApproverConfig(), run.getAppId());
        int total = Math.max(configs.size(), 1);
        createLevel(null, run.getId(), stage.getStageKey(), envId,
                ApprovalTypeEnum.RUN.getCode(), 1, total, configs);
    }

    @Override
    public Long createExempt(Release release, AppEnv env, Integer metric, String reason) {
        if (StrUtil.isBlank(reason)) {
            throw new ServiceException("豁免原因不能为空");
        }
        Approval approval = new Approval();
        approval.setReleaseId(release.getId());
        approval.setEnvId(env == null ? release.getEnvId() : env.getId());
        approval.setType(ApprovalTypeEnum.EXEMPT.getCode());
        approval.setStatus(ApprovalStatusEnum.PENDING.getCode());
        approval.setLevel(1);
        approval.setTotalLevel(1);
        approval.setReason(reason);
        approval.setMetric(metric);
        List<ApproverConfig> configs = resolveConfigs(env == null ? null : env.getApproverConfig(),
                release.getAppId());
        approval.setApproverConfig(configs.isEmpty() ? null : JsonUtil.toJson(configs));
        approval.setApproverId(approverId(configs, 1));
        approval.setExpireAt(expireAt());
        approval.setVersion(0);
        approvalMapper.insert(approval);
        scheduleCard(approval);
        return approval.getId();
    }

    @Override
    public IPage<ApprovalVO> pageList(ApprovalQuery body) {
        IPage<Approval> page = approvalMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                        body.getCurrent(), body.getSize()),
                Wrappers.<Approval>lambdaQuery()
                        .eq(ObjUtil.isNotEmpty(body.getReleaseId()), Approval::getReleaseId, body.getReleaseId())
                        .eq(ObjUtil.isNotEmpty(body.getRunId()), Approval::getRunId, body.getRunId())
                        .eq(ObjUtil.isNotEmpty(body.getStatus()), Approval::getStatus, body.getStatus())
                        .eq(ObjUtil.isNotEmpty(body.getType()), Approval::getType, body.getType())
                        .eq(ObjUtil.isNotEmpty(body.getChannel()), Approval::getChannel, body.getChannel())
                        .orderByDesc(Approval::getCreateTime));
        IPage<ApprovalVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toVO).toList());
        return result;
    }

    @Override
    public ApprovalVO detail(Long id) {
        Approval approval = approvalMapper.selectById(id);
        if (approval == null) {
            throw new ServiceException("审批单不存在");
        }
        return toVO(approval);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ApprovalHandleResult handle(ApprovalHandleDTO body) {
        AuthUser user = AuthUtil.getUser();
        if (user == null) {
            throw new AuthException(HttpStatus.UN_AUTHORIZED, "请先登录");
        }
        return decide(body.getId(), body.getAction(), ApprovalChannelEnum.PLATFORM, user.getId(),
                user.getNickname() != null ? user.getNickname() : user.getAccount(), body.getComment());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ApprovalHandleResult callback(String channel, Long approvalId, String action, String sign,
                                         Long userId, String comment) {
        ApprovalChannelEnum channelEnum = ApprovalChannelEnum.ofName(channel);
        if (channelEnum == null || channelEnum == ApprovalChannelEnum.PLATFORM) {
            throw new ServiceException("审批回调渠道不合法");
        }
        String payload = approvalId + ":" + action + (userId == null ? "" : ":" + userId);
        String expected = CryptoUtil.hmacSha256Hex(payload, properties.getCallbackSecret());
        if (!CryptoUtil.signatureEquals(expected, sign)) {
            throw new AuthException(HttpStatus.UN_AUTHORIZED, "审批回调签名校验失败");
        }
        ApprovalHandleResult result = decide(approvalId, action, channelEnum, userId, null, comment);
        if (result.success()) {
            Map<String, Object> detail = new java.util.HashMap<>();
            detail.put("channel", channelEnum.name());
            detail.put("action", action);
            detail.put("comment", comment);
            auditService.record(action, "approval", approvalId, null, detail);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void expire() {
        List<Approval> approvals = approvalMapper.selectList(Wrappers.<Approval>lambdaQuery()
                .eq(Approval::getStatus, ApprovalStatusEnum.PENDING.getCode())
                .lt(Approval::getExpireAt, new Date())
                .orderByAsc(Approval::getExpireAt).last("limit 100"));
        for (Approval approval : approvals) {
            approval.setStatus(ApprovalStatusEnum.EXPIRED.getCode());
            approval.setHandleTime(new Date());
            approval.setComment("审批超时，系统自动过期");
            approval.setVersion(approval.getVersion() == null ? 1 : approval.getVersion() + 1);
            approvalMapper.updateById(approval);
            publishResolved(approval);
            dispatchResult(approval, "已过期");
        }
    }

    @Override
    public List<Approval> listByRelease(Long releaseId) {
        return approvalMapper.selectList(Wrappers.<Approval>lambdaQuery()
                .eq(Approval::getReleaseId, releaseId).orderByAsc(Approval::getLevel)
                .orderByAsc(Approval::getCreateTime));
    }

    private ApprovalHandleResult decide(Long id, String action, ApprovalChannelEnum channel,
                                        Long userId, String userName, String comment) {
        boolean approve = "approve".equalsIgnoreCase(action);
        if (!approve && !"reject".equalsIgnoreCase(action)) {
            throw new ServiceException("审批动作不合法");
        }
        // 行锁保证双通道并发处理只有一个生效
        Approval approval = approvalMapper.selectOne(Wrappers.<Approval>lambdaQuery()
                .eq(Approval::getId, id).last("for update"));
        if (approval == null) {
            throw new ServiceException("审批单不存在");
        }
        if (!ApprovalStatusEnum.PENDING.getCode().equals(approval.getStatus())) {
            return new ApprovalHandleResult(false, "已处理");
        }
        Long operatorId = userId == null ? AuthUtil.getUserId() : userId;
        if (!canHandle(approval, operatorId, AuthUtil.getUser())) {
            throw new AuthException(HttpStatus.FORBIDDEN, "当前用户无权处理该审批");
        }
        approval.setChannel(channel.getCode());
        approval.setHandleUser(operatorId);
        approval.setHandleTime(new Date());
        approval.setComment(comment);
        approval.setVersion(approval.getVersion() == null ? 1 : approval.getVersion() + 1);
        if (!approve) {
            approval.setStatus(ApprovalStatusEnum.REJECTED.getCode());
            approvalMapper.updateById(approval);
            publishResolved(approval);
            dispatchResult(approval, "已拒绝");
            return new ApprovalHandleResult(true, "已拒绝");
        }
        if (approval.getLevel() != null && approval.getTotalLevel() != null
                && approval.getLevel() < approval.getTotalLevel()) {
            approval.setStatus(ApprovalStatusEnum.APPROVED.getCode());
            approvalMapper.updateById(approval);
            List<ApproverConfig> configs = parseConfigs(approval.getApproverConfig());
            createLevel(approval.getReleaseId(), approval.getRunId(), approval.getStageKey(), approval.getEnvId(),
                    approval.getType(), approval.getLevel() + 1, approval.getTotalLevel(), configs);
            return new ApprovalHandleResult(true, "本级审批通过，已流转下一级");
        }
        approval.setStatus(ApprovalStatusEnum.APPROVED.getCode());
        approvalMapper.updateById(approval);
        publishResolved(approval);
        dispatchResult(approval, "已通过");
        return new ApprovalHandleResult(true, "审批通过");
    }

    private void createLevel(Long releaseId, Long runId, String stageKey, Long envId, Integer type,
                             int level, int total, List<ApproverConfig> configs) {
        Approval approval = new Approval();
        approval.setReleaseId(releaseId);
        approval.setRunId(runId);
        approval.setStageKey(stageKey);
        approval.setEnvId(envId);
        approval.setType(type);
        approval.setStatus(ApprovalStatusEnum.PENDING.getCode());
        approval.setLevel(level);
        approval.setTotalLevel(total);
        approval.setApproverConfig(configs.isEmpty() ? null : JsonUtil.toJson(configs));
        approval.setApproverId(approverId(configs, level));
        approval.setExpireAt(expireAt());
        approval.setVersion(0);
        approvalMapper.insert(approval);
        scheduleCard(approval);
    }

    private Long approverId(List<ApproverConfig> configs, int level) {
        if (configs == null || level < 1 || level > configs.size()) {
            return null;
        }
        ApproverConfig config = configs.get(level - 1);
        if (CollUtil.isEmpty(config.getIds())) {
            return null;
        }
        if ("USER".equalsIgnoreCase(config.getType())) {
            return config.getIds().get(0);
        }
        if ("ROLE".equalsIgnoreCase(config.getType())) {
            try {
                List<Long> userIds = systemFeign.listUserIdsByRoles(config.getIds());
                return CollUtil.isEmpty(userIds) ? null : userIds.get(0);
            } catch (Exception e) {
                log.warn("Resolve role approver identity failed, roleIds={}", config.getIds(), e);
                return null;
            }
        }
        return null;
    }

    /**
     * 当前级别是否允许该用户处理；USER 比对用户id，ROLE 比对角色id
     */
    private boolean canHandle(Approval approval, Long operatorId, AuthUser operator) {
        return com.th.devops.biz.approval.ApprovalAuthorizer.canHandle(approval.getApproverId(),
                parseConfigs(approval.getApproverConfig()), approval.getLevel(), operatorId,
                operator == null ? null : operator.getRoleId());
    }

    private Date expireAt() {
        return new Date(System.currentTimeMillis()
                + DevopsConst.APPROVAL_TIMEOUT_HOURS * 3600_000L);
    }

    private void scheduleCard(Approval approval) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cardSender.send(approval);
                }
            });
        } else {
            cardSender.send(approval);
        }
    }

    private void publishResolved(Approval approval) {
        eventPublisher.publishEvent(new ApprovalResolvedEvent(approval.getId(), approval.getReleaseId(),
                approval.getRunId(), approval.getStageKey(), approval.getType(), approval.getMetric(),
                ApprovalStatusEnum.of(approval.getStatus()),
                approval.getHandleUser(), approval.getComment()));
    }

    private void dispatchResult(Approval approval, String statusText) {
        AppEnv env = approval.getEnvId() == null ? null : appEnvMapper.selectById(approval.getEnvId());
        Map<String, Object> context = new java.util.HashMap<>();
        context.put("statusText", statusText);
        context.put("envType", env == null ? null : env.getType());
        context.put("envName", env == null ? null : env.getName());
        context.put("url", properties.getGatewayBaseUrl()
                + (approval.getReleaseId() != null
                ? "/releases/" + approval.getReleaseId() : "/runs/" + approval.getRunId()));
        notifyService.dispatch(NotifyEventEnum.APPROVAL_RESULT, context);
    }

    /**
     * 环境未配置审批人时，用应用发布经理/负责人作为候选
     */
    private List<ApproverConfig> resolveConfigs(String envConfig, Long appId) {
        List<ApproverConfig> configs = parseConfigs(envConfig);
        if (!configs.isEmpty() || appId == null) {
            return configs;
        }
        List<AppMember> members = appMemberMapper.selectList(Wrappers.<AppMember>lambdaQuery()
                .eq(AppMember::getAppId, appId)
                .in(AppMember::getRole, "RELEASE", "OWNER"));
        if (members.isEmpty()) {
            return List.of();
        }
        ApproverConfig config = new ApproverConfig();
        config.setType("USER");
        config.setIds(members.stream().map(AppMember::getUserId).distinct().toList());
        return List.of(config);
    }

    private List<ApproverConfig> parseConfigs(String json) {
        if (StrUtil.isBlank(json)) {
            return List.of();
        }
        try {
            ApproverConfig[] configs = JsonUtil.toBean(json, ApproverConfig[].class);
            return configs == null ? List.of() : Arrays.asList(configs);
        } catch (Exception e) {
            log.warn("Invalid approver config", e);
            return List.of();
        }
    }

    private ApprovalVO toVO(Approval approval) {
        ApprovalVO vo = new ApprovalVO();
        vo.setId(approval.getId());
        vo.setReleaseId(approval.getReleaseId());
        vo.setRunId(approval.getRunId());
        vo.setType(approval.getType());
        vo.setStatus(approval.getStatus());
        vo.setLevel(approval.getLevel());
        vo.setTotalLevel(approval.getTotalLevel());
        vo.setApproverId(approval.getApproverId());
        vo.setChannel(approval.getChannel());
        vo.setComment(approval.getComment());
        vo.setHandleUser(approval.getHandleUser());
        vo.setHandleTime(approval.getHandleTime());
        vo.setExpireAt(approval.getExpireAt());
        vo.setReason(approval.getReason());
        vo.setCreateTime(approval.getCreateTime());
        return vo;
    }
}
