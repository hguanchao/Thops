package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.security.utils.AuthUtil;
import com.th.devops.api.dto.AiAnalysisResult;
import com.th.devops.api.dto.AiFeedbackDTO;
import com.th.devops.api.entity.AiAnalysis;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.Pipeline;
import com.th.devops.api.entity.Run;
import com.th.devops.api.entity.RunStage;
import com.th.devops.api.enums.AiCategoryEnum;
import com.th.devops.api.enums.AiStatusEnum;
import com.th.devops.api.enums.NotifyEventEnum;
import com.th.devops.api.enums.RunStatusEnum;
import com.th.devops.api.enums.StageStatusEnum;
import com.th.devops.api.vo.AiAnalysisVO;
import com.th.devops.biz.ai.AiGateway;
import com.th.devops.biz.ai.PromptBuilder;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.mapper.AiAnalysisMapper;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.PipelineMapper;
import com.th.devops.biz.mapper.RunMapper;
import com.th.devops.biz.mapper.RunStageMapper;
import com.th.devops.biz.pipeline.RunFinishedEvent;
import com.th.devops.biz.service.IAiService;
import com.th.devops.biz.service.INotifyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * AI 归因服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiServiceImpl implements IAiService {

    private final AiGateway aiGateway;
    private final PromptBuilder promptBuilder;
    private final AiAnalysisMapper aiAnalysisMapper;
    private final RunMapper runMapper;
    private final RunStageMapper runStageMapper;
    private final AppMapper appMapper;
    private final PipelineMapper pipelineMapper;
    private final AppEnvMapper appEnvMapper;
    private final INotifyService notifyService;
    private final DevopsProperties properties;

    @Override
    public AiAnalysisVO analyze(Long runId, boolean manual) {
        Run run = runMapper.selectById(runId);
        if (run == null) {
            throw new ServiceException("运行不存在");
        }
        if (!RunStatusEnum.FAILED.getCode().equals(run.getStatus())) {
            throw new ServiceException("仅失败运行可归因");
        }
        AiAnalysis existing = aiAnalysisMapper.selectOne(Wrappers.<AiAnalysis>lambdaQuery()
                .eq(AiAnalysis::getRunId, runId).last("limit 1"));
        if (existing != null && !manual && AiStatusEnum.SUCCESS.getCode().equals(existing.getStatus())) {
            return toVO(existing);
        }
        AiAnalysis analysis = existing == null ? new AiAnalysis() : existing;
        analysis.setRunId(runId);
        analysis.setStageKey(failedStageKey(run));
        String response = null;
        try {
            response = aiGateway.chat(promptBuilder.build(run));
            AiAnalysisResult parsed = parse(response);
            analysis.setCategory(AiCategoryEnum.ofName(parsed.getCategory()).getCode());
            analysis.setConclusion(truncate(parsed.getConclusion(), 1000));
            analysis.setEvidence(parsed.getEvidence());
            analysis.setSuggestion(parsed.getSuggestion());
            analysis.setConfidence(clamp(parsed.getConfidence()));
            analysis.setRawResponse(truncate(response, 8000));
            analysis.setStatus(AiStatusEnum.SUCCESS.getCode());
        } catch (Exception e) {
            log.warn("AI analyze failed, runId={}", runId, e);
            analysis.setCategory(AiCategoryEnum.OTHER.getCode());
            if (response != null) {
                // 模型已返回但结构不合法：按「其他」兜底，保留原始响应
                analysis.setConclusion("模型返回格式异常，已按其他归类");
                analysis.setConfidence(BigDecimal.ZERO);
                analysis.setRawResponse(truncate(response, 8000));
                analysis.setStatus(AiStatusEnum.SUCCESS.getCode());
            } else {
                // 模型不可用只降级，不影响运行状态
                analysis.setConclusion("模型不可用，归因未执行");
                analysis.setStatus(AiStatusEnum.SKIPPED.getCode());
                analysis.setRawResponse(truncate(e.getMessage(), 2000));
            }
        }
        if (existing == null) {
            aiAnalysisMapper.insert(analysis);
        } else {
            aiAnalysisMapper.updateById(analysis);
        }
        return toVO(analysis);
    }

    @Override
    public boolean feedback(AiFeedbackDTO body) {
        AiAnalysis analysis = aiAnalysisMapper.selectById(body.getId());
        if (analysis == null) {
            throw new ServiceException("归因记录不存在");
        }
        if (body.getFeedback() == null || (body.getFeedback() != 1 && body.getFeedback() != 2)) {
            throw new ServiceException("反馈值不合法");
        }
        analysis.setFeedback(body.getFeedback());
        analysis.setFeedbackUser(AuthUtil.getUserId());
        return aiAnalysisMapper.updateById(analysis) > 0;
    }

    @Override
    @Async("devopsTaskExecutor")
    @EventListener
    public void onRunFinished(RunFinishedEvent event) {
        if (event.success()) {
            return;
        }
        String conclusion = null;
        try {
            AiAnalysisVO analysis = analyze(event.runId(), false);
            conclusion = analysis.getStatus() != null && AiStatusEnum.SUCCESS.getCode().equals(analysis.getStatus())
                    ? analysis.getConclusion() : "归因未执行";
        } catch (Exception e) {
            log.warn("Auto AI analyze failed, runId={}", event.runId(), e);
        }
        notifyFailure(event.runId(), conclusion);
    }

    private void notifyFailure(Long runId, String conclusion) {
        Run run = runMapper.selectById(runId);
        if (run == null) {
            return;
        }
        App app = appMapper.selectById(run.getAppId());
        Pipeline pipeline = pipelineMapper.selectById(run.getPipelineId());
        AppEnv env = run.getEnvId() == null ? null : appEnvMapper.selectById(run.getEnvId());
        Map<String, Object> context = new HashMap<>();
        context.put("appName", app == null ? "-" : app.getCode() + " / " + app.getName());
        context.put("pipelineName", pipeline == null ? "-" : pipeline.getName());
        context.put("envType", env == null ? null : env.getType());
        context.put("envName", env == null ? "-" : env.getName());
        context.put("statusText", "失败");
        context.put("triggerAccount", run.getTriggerAccount());
        context.put("duration", run.getDuration() == null ? "-" : run.getDuration() + "s");
        context.put("conclusion", conclusion);
        context.put("url", properties.getGatewayBaseUrl() + "/runs/" + runId);
        notifyService.dispatch(NotifyEventEnum.RUN_FAILED, context);
    }

    private AiAnalysisResult parse(String response) {
        if (StrUtil.isBlank(response)) {
            throw new IllegalStateException("模型返回为空");
        }
        String json = response.trim();
        int start = json.indexOf('{');
        int end = json.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalStateException("模型返回非 JSON");
        }
        AiAnalysisResult result = JsonUtil.toBean(json.substring(start, end + 1), AiAnalysisResult.class);
        if (result == null || StrUtil.isBlank(result.getConclusion())) {
            throw new IllegalStateException("模型返回缺少 conclusion");
        }
        return result;
    }

    private String failedStageKey(Run run) {
        RunStage stage = runStageMapper.selectOne(Wrappers.<RunStage>lambdaQuery()
                .eq(RunStage::getRunId, run.getId())
                .eq(RunStage::getStatus, StageStatusEnum.FAILED.getCode())
                .orderByAsc(RunStage::getOrderNum).last("limit 1"));
        return stage == null ? null : stage.getStageKey();
    }

    private BigDecimal clamp(BigDecimal confidence) {
        if (confidence == null) {
            return null;
        }
        if (confidence.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }
        if (confidence.compareTo(BigDecimal.ONE) > 0) {
            return BigDecimal.ONE;
        }
        return confidence;
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() > max ? value.substring(0, max) : value;
    }

    private AiAnalysisVO toVO(AiAnalysis analysis) {
        AiAnalysisVO vo = BeanUtil.copy(analysis, AiAnalysisVO.class);
        return vo;
    }
}
