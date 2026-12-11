package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.cache.utils.RedisUtil;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.http.HttpStatus;
import com.th.common.core.utils.CryptoUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.Pipeline;
import com.th.devops.api.entity.Repo;
import com.th.devops.api.enums.AppStatusEnum;
import com.th.devops.api.enums.TriggerTypeEnum;
import com.th.devops.biz.constant.DevopsConst;
import com.th.devops.biz.constant.DevopsError;
import com.th.devops.biz.git.GitProvider;
import com.th.devops.biz.git.GitProviderFactory;
import com.th.devops.biz.git.WebhookEvent;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.PipelineMapper;
import com.th.devops.biz.mapper.RepoMapper;
import com.th.devops.biz.pipeline.TriggerRuleMatcher;
import com.th.devops.biz.service.IAppService;
import com.th.devops.biz.service.IRunService;
import com.th.devops.biz.service.IWebhookService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Webhook 接收实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookServiceImpl implements IWebhookService {

    private final AppMapper appMapper;
    private final RepoMapper repoMapper;
    private final PipelineMapper pipelineMapper;
    private final GitProviderFactory gitProviderFactory;
    private final TriggerRuleMatcher triggerRuleMatcher;
    private final CipherTemplate cipherTemplate;
    private final IRunService runService;
    private final IAppService appService;

    @Override
    public int handle(String appCode, Map<String, String> headers, String body) {
        App app = appService.getByCode(appCode);
        if (app == null || AppStatusEnum.ARCHIVED.getCode().equals(app.getStatus())) {
            // 应用不存在或已归档：按未命中处理，不暴露内部状态
            return 0;
        }
        if (app.getRepoId() == null || StrUtil.isBlank(app.getWebhookCipher())) {
            throw new ServiceException(DevopsError.REPO_NOT_BOUND, "应用未完成代码源或 webhook 配置");
        }
        Repo repo = repoMapper.selectById(app.getRepoId());
        if (repo == null) {
            throw new ServiceException(DevopsError.REPO_NOT_BOUND, "代码源不存在");
        }
        String secret;
        try {
            secret = cipherTemplate.decrypt(app.getWebhookCipher());
        } catch (Exception e) {
            throw new ServiceException(HttpStatus.UN_AUTHORIZED, "webhook 密钥不可用");
        }
        if (StrUtil.isBlank(secret)) {
            throw new ServiceException(HttpStatus.UN_AUTHORIZED, "webhook 密钥未配置");
        }
        GitProvider provider = gitProviderFactory.get(repo.getType());
        if (!provider.verifyWebhook(secret, headers, body)) {
            throw new ServiceException(HttpStatus.UN_AUTHORIZED, "webhook 验签失败");
        }
        WebhookEvent event = provider.parseWebhook(headers, body);
        if (event == null) {
            return 0;
        }
        if (!deduplicate(event.getDeliveryId(), body)) {
            log.debug("Duplicate webhook delivery ignored, app={}, delivery={}", appCode, event.getDeliveryId());
            return 0;
        }
        List<Pipeline> pipelines = pipelineMapper.selectList(Wrappers.<Pipeline>lambdaQuery()
                .eq(Pipeline::getAppId, app.getId()).eq(Pipeline::getStatus, 1));
        if (CollUtil.isEmpty(pipelines)) {
            return 0;
        }
        enrichChangedPaths(repo, provider, event, pipelines);
        int triggered = 0;
        for (Pipeline pipeline : pipelines) {
            if (!triggerRuleMatcher.matches(pipeline.getTriggerConfig(), event)) {
                continue;
            }
            try {
                Long runId = runService.startByWebhook(app, pipeline, event);
                if (runId != null) {
                    triggered++;
                }
            } catch (org.springframework.dao.DataIntegrityViolationException e) {
                // 并发投递同一 commit 时由 dev_run 唯一索引兜底，视为重复事件
                log.debug("Duplicate run detected by unique index, pipeline={}", pipeline.getId());
            }
        }
        return triggered;
    }

    /**
     * MR/Tag 事件默认不带变更文件，存在路径过滤时按需拉取
     */
    private void enrichChangedPaths(Repo repo, GitProvider provider, WebhookEvent event,
                                    List<Pipeline> pipelines) {
        if (!event.getChangedPaths().isEmpty()) {
            return;
        }
        if (!TriggerTypeEnum.MR.getCode().equals(event.getTriggerType())
                && !TriggerTypeEnum.TAG.getCode().equals(event.getTriggerType())) {
            return;
        }
        boolean needPaths = pipelines.stream()
                .anyMatch(pipeline -> triggerRuleMatcher.hasPathFilter(pipeline.getTriggerConfig()));
        if (!needPaths || StrUtil.isBlank(repo.getTokenCipher())) {
            return;
        }
        try {
            String token = cipherTemplate.decrypt(repo.getTokenCipher());
            if (StrUtil.isNotBlank(token)) {
                event.setChangedPaths(provider.changedPaths(repo.getUrl(), token, event));
            }
        } catch (Exception e) {
            // 拉取失败按无变更文件处理，保留 fail-open 行为
            log.warn("Load changed paths failed, repo={}, event={}", repo.getId(), event.getEvent(), e);
        }
    }

    private boolean deduplicate(String deliveryId, String body) {
        String id = StrUtil.isBlank(deliveryId) ? CryptoUtil.sha256Hex(body) : deliveryId;
        try {
            return RedisUtil.setNx(DevopsConst.WEBHOOK_DEDUP_PREFIX + id, "1",
                    DevopsConst.WEBHOOK_DEDUP_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            // Redis 不可用时交给 dev_run 的唯一索引兜底，不阻断事件接收
            log.warn("Webhook dedup cache unavailable, fallback to database unique index", e);
            return true;
        }
    }
}
