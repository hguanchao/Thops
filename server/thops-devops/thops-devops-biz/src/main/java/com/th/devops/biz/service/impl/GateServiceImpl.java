package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.devops.api.dto.GateCallbackDTO;
import com.th.devops.api.dto.GateExemptDTO;
import com.th.devops.api.dto.env.GateThreshold;
import com.th.devops.api.dto.query.GateQuery;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.GateResult;
import com.th.devops.api.entity.Release;
import com.th.devops.api.enums.EnvTypeEnum;
import com.th.devops.api.enums.FlagEnum;
import com.th.devops.api.enums.GateMetricEnum;
import com.th.devops.api.enums.GateScopeEnum;
import com.th.devops.api.enums.GateSource;
import com.th.devops.api.enums.ReleaseStatusEnum;
import com.th.devops.api.vo.GateResultVO;
import com.th.devops.biz.gate.GateEvaluator;
import com.th.devops.biz.gate.PrometheusQuerier;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.GateResultMapper;
import com.th.devops.biz.mapper.ReleaseMapper;
import com.th.devops.biz.service.IApprovalService;
import com.th.devops.biz.service.IGateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * 门禁服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GateServiceImpl implements IGateService {

    private final GateResultMapper gateResultMapper;
    private final ReleaseMapper releaseMapper;
    private final AppEnvMapper appEnvMapper;
    private final GateEvaluator gateEvaluator;
    private final PrometheusQuerier prometheusQuerier;
    private final IApprovalService approvalService;

    @Override
    public IPage<GateResultVO> pageList(GateQuery body) {
        IPage<GateResult> page = gateResultMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(body.getCurrent(), body.getSize()),
                Wrappers.<GateResult>lambdaQuery()
                        .eq(ObjUtil.isNotEmpty(body.getScope()), GateResult::getScope, body.getScope())
                        .eq(ObjUtil.isNotEmpty(body.getRunId()), GateResult::getRunId, body.getRunId())
                        .eq(ObjUtil.isNotEmpty(body.getReleaseId()), GateResult::getReleaseId, body.getReleaseId())
                        .eq(ObjUtil.isNotEmpty(body.getPassed()), GateResult::getPassed, body.getPassed())
                        .orderByDesc(GateResult::getCreateTime));
        IPage<GateResultVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toVO).toList());
        return result;
    }

    @Override
    public boolean evaluateStage(GateCallbackDTO body) {
        GateMetricEnum metric = metricOf(body.getMetric());
        if (metric == null) {
            throw new ServiceException("门禁指标不合法");
        }
        String operator = StrUtil.isBlank(body.getOperator()) ? ">=" : body.getOperator();
        boolean passed = gateEvaluator.evaluate(body.getActual(), body.getThreshold(), operator);
        GateResult result = new GateResult();
        result.setScope(GateScopeEnum.STAGE.getCode());
        result.setRunId(body.getRunId());
        result.setStageKey(body.getStageKey());
        result.setTaskKey(body.getTaskKey());
        result.setMetric(metric.getCode());
        result.setOperator(operator);
        result.setThreshold(body.getThreshold());
        result.setActual(body.getActual());
        result.setPassed(passed ? 1 : 0);
        result.setSource(StrUtil.isBlank(body.getSource()) ? GateSource.JENKINS : body.getSource());
        result.setReportUrl(body.getReportUrl());
        result.setDetail(body.getDetail() == null ? null : JsonUtil.toJson(body.getDetail()));
        gateResultMapper.insert(result);
        return passed;
    }

    @Override
    public List<GateResult> evaluateRelease(Release release, AppEnv env) {
        List<GateThreshold> thresholds = thresholds(env);
        for (GateThreshold threshold : thresholds) {
            if (StrUtil.isBlank(threshold.getPromql())) {
                continue;
            }
            BigDecimal actual = prometheusQuerier.query(threshold.getPromql(), threshold.getWindowMinutes());
            String operator = StrUtil.isBlank(threshold.getOperator()) ? "<=" : threshold.getOperator();
            boolean passed = actual != null
                    && gateEvaluator.evaluate(actual, threshold.getThreshold(), operator);
            GateResult result = new GateResult();
            result.setScope(GateScopeEnum.RELEASE.getCode());
            result.setReleaseId(release.getId());
            result.setMetric(threshold.getMetric());
            result.setOperator(operator);
            result.setThreshold(threshold.getThreshold());
            result.setActual(actual);
            result.setPassed(passed ? 1 : 0);
            result.setSource(GateSource.PLATFORM);
            result.setDetail(actual == null ? "{\"message\":\"指标无数据\"}" : null);
            gateResultMapper.insert(result);
        }
        return listByRelease(release.getId());
    }

    @Override
    public void recordSmoke(Long releaseId, boolean passed, String detail) {
        GateResult result = new GateResult();
        result.setScope(GateScopeEnum.RELEASE.getCode());
        result.setReleaseId(releaseId);
        result.setMetric(GateMetricEnum.SMOKE.getCode());
        result.setOperator("==");
        result.setThreshold(BigDecimal.ONE);
        result.setActual(passed ? BigDecimal.ONE : BigDecimal.ZERO);
        result.setPassed(passed ? 1 : 0);
        result.setSource(GateSource.PLATFORM);
        result.setDetail(JsonUtil.toJson(java.util.Map.of("message", detail == null ? "" : detail)));
        gateResultMapper.insert(result);
    }

    @Override
    public boolean releaseGatePassed(Long releaseId) {
        List<GateResult> results = listByRelease(releaseId);
        return CollUtil.isNotEmpty(results) && results.stream().allMatch(item -> FlagEnum.YES.getCode().equals(item.getPassed()));
    }

    @Override
    public boolean hasPassedStagingGate(Long appId, Long artifactId) {
        List<Release> releases = releaseMapper.selectList(Wrappers.<Release>lambdaQuery()
                .eq(Release::getAppId, appId)
                .eq(Release::getArtifactId, artifactId)
                .eq(Release::getStatus, ReleaseStatusEnum.DEPLOYED.getCode()));
        for (Release release : releases) {
            AppEnv env = appEnvMapper.selectById(release.getEnvId());
            if (env != null && EnvTypeEnum.STAGING.getCode().equals(env.getType())
                    && releaseGatePassed(release.getId())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void grantExempt(Long releaseId, Integer metric) {
        GateResult result = new GateResult();
        result.setScope(GateScopeEnum.RELEASE.getCode());
        result.setReleaseId(releaseId);
        result.setMetric(metric == null ? GateMetricEnum.SMOKE.getCode() : metric);
        result.setOperator("==");
        result.setThreshold(BigDecimal.ONE);
        result.setActual(BigDecimal.ONE);
        result.setPassed(1);
        result.setSource(GateSource.EXEMPT);
        result.setDetail("{\"message\":\"门禁豁免审批通过\"}");
        gateResultMapper.insert(result);
    }

    @Override
    public Long requestExempt(GateExemptDTO body) {
        Release release = releaseMapper.selectById(body.getReleaseId());
        if (release == null) {
            throw new ServiceException("发布单不存在");
        }
        AppEnv env = appEnvMapper.selectById(release.getEnvId());
        return approvalService.createExempt(release, env, body.getMetric(), body.getReason());
    }

    @Override
    public List<GateResult> listByRelease(Long releaseId) {
        return gateResultMapper.selectList(Wrappers.<GateResult>lambdaQuery()
                .eq(GateResult::getReleaseId, releaseId)
                .orderByAsc(GateResult::getCreateTime));
    }

    private GateMetricEnum metricOf(String metric) {
        if (StrUtil.isBlank(metric)) {
            return null;
        }
        GateMetricEnum byName = GateMetricEnum.ofName(metric);
        if (byName != null) {
            return byName;
        }
        try {
            return GateMetricEnum.of(Integer.valueOf(metric));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private List<GateThreshold> thresholds(AppEnv env) {
        if (env == null || StrUtil.isBlank(env.getGateConfig())) {
            return List.of();
        }
        try {
            GateThreshold[] thresholds = JsonUtil.toBean(env.getGateConfig(), GateThreshold[].class);
            return thresholds == null ? List.of() : Arrays.asList(thresholds);
        } catch (Exception e) {
            log.warn("Invalid gate config, envId={}", env.getId(), e);
            return List.of();
        }
    }

    private GateResultVO toVO(GateResult result) {
        GateResultVO vo = new GateResultVO();
        vo.setId(result.getId());
        vo.setScope(result.getScope());
        vo.setRunId(result.getRunId());
        vo.setReleaseId(result.getReleaseId());
        vo.setStageKey(result.getStageKey());
        vo.setTaskKey(result.getTaskKey());
        vo.setMetric(result.getMetric());
        vo.setOperator(result.getOperator());
        vo.setThreshold(result.getThreshold());
        vo.setActual(result.getActual());
        vo.setPassed(result.getPassed());
        vo.setSource(result.getSource());
        vo.setReportUrl(result.getReportUrl());
        vo.setDetail(result.getDetail());
        vo.setCreateTime(result.getCreateTime());
        return vo;
    }
}
