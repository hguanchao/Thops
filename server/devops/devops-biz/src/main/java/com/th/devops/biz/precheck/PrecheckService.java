package com.th.devops.biz.precheck;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.dto.pipeline.PipelineDefinition;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.PrecheckReview;
import com.th.devops.api.entity.Repo;
import com.th.devops.api.entity.Run;
import com.th.devops.api.entity.RunStage;
import com.th.devops.biz.ai.AiGateway;
import com.th.devops.biz.git.CodeDiff;
import com.th.devops.biz.git.GitProvider;
import com.th.devops.biz.git.GitProviderFactory;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.PrecheckReviewMapper;
import com.th.devops.biz.mapper.RepoMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 预检审查：AI 优先，失败时使用内置规则兜底
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PrecheckService {

    private final AppMapper appMapper;
    private final RepoMapper repoMapper;
    private final CipherTemplate cipherTemplate;
    private final GitProviderFactory gitProviderFactory;
    private final AiGateway aiGateway;
    private final PrecheckPromptBuilder promptBuilder;
    private final PrecheckReviewMapper reviewMapper;

    /**
     * 执行预检审查
     *
     * @param run   运行
     * @param stage 预检阶段
     * @return 审查结果
     */
    public PrecheckReview review(Run run, RunStage stage) {
        PipelineDefinition definition = parseDefinition(run.getDefinition());
        CodeDiff diff = loadDiff(run);
        PrecheckResult result;
        String rawResponse = null;
        String errorMsg = null;
        int source = 1;
        try {
            rawResponse = aiGateway.chat(promptBuilder.build(run, definition, diff));
            result = parse(rawResponse);
        } catch (Exception e) {
            log.warn("AI precheck unavailable, use fallback, runId={}", run.getId(), e);
            result = PrecheckFallbackReviewer.review(definition, diff);
            source = 2;
            errorMsg = e.getMessage();
        }
        if (result == null) {
            result = PrecheckFallbackReviewer.review(definition, diff);
            source = 2;
        }
        return save(run, stage, source, result, rawResponse, errorMsg);
    }

    private PrecheckResult parse(String response) {
        if (StrUtil.isBlank(response)) {
            return null;
        }
        int start = response.indexOf('{');
        int end = response.lastIndexOf('}');
        if (start < 0 || end <= start) {
            return null;
        }
        PrecheckResult result = JsonUtil.toBean(response.substring(start, end + 1), PrecheckResult.class);
        if (result == null || StrUtil.isBlank(result.getSummary())) {
            return null;
        }
        return result;
    }

    private PrecheckReview save(Run run, RunStage stage, int source, PrecheckResult result,
                                String rawResponse, String errorMsg) {
        PrecheckReview review = reviewMapper.selectOne(Wrappers.<PrecheckReview>lambdaQuery()
                .eq(PrecheckReview::getRunId, run.getId())
                .eq(PrecheckReview::getStageKey, stage.getStageKey()).last("limit 1"));
        if (review == null) {
            review = new PrecheckReview();
            review.setRunId(run.getId());
            review.setStageKey(stage.getStageKey());
        }
        review.setSource(source);
        review.setStatus(result.isPassed() ? 1 : 2);
        review.setSeverity(result.getSeverity());
        review.setSummary(result.getSummary());
        review.setFindings(JsonUtil.toJson(result.getFindings()));
        review.setRawResponse(StrUtil.isBlank(rawResponse) ? null
                : (rawResponse.length() > 8000 ? rawResponse.substring(0, 8000) : rawResponse));
        review.setErrorMsg(errorMsg);
        if (review.getId() == null) {
            reviewMapper.insert(review);
        } else {
            reviewMapper.updateById(review);
        }
        return review;
    }

    private CodeDiff loadDiff(Run run) {
        App app = appMapper.selectById(run.getAppId());
        if (app == null || app.getRepoId() == null || StrUtil.isBlank(run.getCommitSha())) {
            return new CodeDiff(run.getBaseSha(), run.getCommitSha(), java.util.List.of());
        }
        Repo repo = repoMapper.selectById(app.getRepoId());
        if (repo == null || StrUtil.isBlank(repo.getTokenCipher())) {
            return new CodeDiff(run.getBaseSha(), run.getCommitSha(), java.util.List.of());
        }
        try {
            String token = cipherTemplate.decrypt(repo.getTokenCipher());
            GitProvider provider = gitProviderFactory.get(repo.getType());
            return provider.diff(repo.getUrl(), token, run.getBaseSha(), run.getCommitSha());
        } catch (Exception e) {
            log.warn("Load precheck diff failed, runId={}", run.getId(), e);
            return new CodeDiff(run.getBaseSha(), run.getCommitSha(), java.util.List.of());
        }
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
}
