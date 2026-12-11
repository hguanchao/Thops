package com.th.devops.biz.jenkins;

import com.th.common.core.utils.StrUtil;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.Pipeline;
import com.th.devops.api.entity.Repo;
import com.th.devops.api.entity.Run;
import com.th.devops.api.entity.RunStage;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.PipelineMapper;
import com.th.devops.biz.mapper.RepoMapper;
import com.th.devops.biz.pipeline.PipelineSavedEvent;
import com.th.devops.biz.service.IRepoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.StreamUtils;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Jenkins job 同步与触发
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JenkinsJobSyncer {

    private final JenkinsClient jenkinsClient;
    private final AppMapper appMapper;
    private final PipelineMapper pipelineMapper;
    private final RepoMapper repoMapper;
    private final IRepoService repoService;
    private final DevopsProperties properties;

    /**
     * 流水线保存后异步同步 job，失败只记日志，触发时再明确报错
     *
     * @param event 保存事件
     */
    @Async("devopsTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPipelineSaved(PipelineSavedEvent event) {
        try {
            Pipeline pipeline = pipelineMapper.selectById(event.pipelineId());
            App app = appMapper.selectById(event.appId());
            if (pipeline == null || app == null) {
                return;
            }
            jenkinsClient.createOrUpdate(jenkinsClient.jobName(app.getCode(), pipeline.getCode()),
                    renderJobConfig(app, pipeline));
        } catch (Exception e) {
            log.warn("Sync Jenkins job after commit failed, pipelineId={}", event.pipelineId(), e);
        }
    }

    /**
     * 触发阶段构建
     *
     * @param app       应用
     * @param pipeline  流水线
     * @param run       运行
     * @param stage     阶段
     * @param tasksJson 任务参数
     * @return 构建号，未取到返回 0
     */
    public int trigger(App app, Pipeline pipeline, Run run, RunStage stage, String tasksJson) {
        String jobName = jenkinsClient.jobName(app.getCode(), pipeline.getCode());
        if (!jenkinsClient.exists(jobName)) {
            jenkinsClient.createOrUpdate(jobName, renderJobConfig(app, pipeline));
        }
        Map<String, String> params = new HashMap<>();
        params.put("RUN_ID", String.valueOf(run.getId()));
        params.put("STAGE_KEY", stage.getStageKey());
        params.put("APP_CODE", app.getCode());
        params.put("PIPELINE_CODE", pipeline.getCode());
        params.put("BRANCH", run.getBranch() == null ? "" : run.getBranch());
        Repo repo = app.getRepoId() == null ? null : repoMapper.selectById(app.getRepoId());
        params.put("GIT_URL", repo == null || repo.getUrl() == null ? "" : repo.getUrl());
        if (repo != null && StrUtil.isNotBlank(repo.getTokenCipher())) {
            String credentialId = "thops-repo-" + repo.getId();
            jenkinsClient.upsertCredential(credentialId, "oauth2", repoService.decryptToken(repo));
            params.put("GIT_CREDENTIALS_ID", credentialId);
        }
        params.put("COMMIT_SHA", run.getCommitSha() == null ? "" : run.getCommitSha());
        params.put("TASKS", tasksJson == null ? "[]" : tasksJson);
        params.put("CALLBACK_URL", properties.getGatewayBaseUrl() + "/thops-devops/api/callback/stage");
        return jenkinsClient.trigger(jobName, params);
    }

    private String renderJobConfig(App app, Pipeline pipeline) {
        try {
            ClassPathResource resource = new ClassPathResource("jenkins/thopsPipeline.xml");
            String template = StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
            return template.replace("{{APP_CODE}}", app.getCode())
                    .replace("{{PIPELINE_CODE}}", pipeline.getCode());
        } catch (Exception e) {
            throw new IllegalStateException("Jenkins job 模板读取失败", e);
        }
    }
}
