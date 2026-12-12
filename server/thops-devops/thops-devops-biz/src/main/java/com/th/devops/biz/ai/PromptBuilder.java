package com.th.devops.biz.ai;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.EnvVariable;
import com.th.devops.api.entity.Pipeline;
import com.th.devops.api.entity.Run;
import com.th.devops.api.entity.RunStage;
import com.th.devops.api.entity.RunTask;
import com.th.devops.api.enums.FlagEnum;
import com.th.devops.api.enums.RunStatusEnum;
import com.th.devops.api.enums.StageStatusEnum;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.EnvVariableMapper;
import com.th.devops.biz.mapper.PipelineMapper;
import com.th.devops.biz.mapper.RunMapper;
import com.th.devops.biz.mapper.RunStageMapper;
import com.th.devops.biz.mapper.RunTaskMapper;
import com.th.devops.biz.util.LogUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 失败归因 Prompt 构造
 */
@Component
@RequiredArgsConstructor
public class PromptBuilder {

    private final RunMapper runMapper;
    private final RunStageMapper runStageMapper;
    private final RunTaskMapper runTaskMapper;
    private final AppMapper appMapper;
    private final PipelineMapper pipelineMapper;
    private final EnvVariableMapper envVariableMapper;
    private final CipherTemplate cipherTemplate;
    private final DevopsProperties properties;

    /**
     * 构造 prompt
     *
     * @param run 运行
     * @return prompt
     */
    public String build(Run run) {
        StringBuilder builder = new StringBuilder(template()).append("\n\n");
        App app = appMapper.selectById(run.getAppId());
        Pipeline pipeline = pipelineMapper.selectById(run.getPipelineId());
        builder.append("## 运行信息\n");
        builder.append("应用：").append(app == null ? "-" : app.getCode() + " / " + app.getName()).append('\n');
        builder.append("流水线：").append(pipeline == null ? "-" : pipeline.getName()).append('\n');
        builder.append("分支：").append(StrUtil.toStr(run.getBranch())).append('\n');
        builder.append("commit：").append(StrUtil.toStr(run.getCommitSha())).append('\n');
        builder.append("触发人：").append(StrUtil.toStr(run.getTriggerAccount())).append('\n');
        List<RunStage> stages = runStageMapper.selectList(Wrappers.<RunStage>lambdaQuery()
                .eq(RunStage::getRunId, run.getId()).orderByAsc(RunStage::getOrderNum));
        RunStage failedStage = stages.stream()
                .filter(stage -> StageStatusEnum.FAILED.getCode().equals(stage.getStatus()))
                .findFirst().orElse(null);
        builder.append("失败阶段：").append(failedStage == null ? "未知" : failedStage.getStageName()).append('\n');
        if (failedStage != null) {
            builder.append("阶段类型：").append(failedStage.getStageType())
                    .append("，执行体：").append(failedStage.getExecutor()).append('\n');
            List<RunTask> tasks = runTaskMapper.selectList(Wrappers.<RunTask>lambdaQuery()
                    .eq(RunTask::getStageId, failedStage.getId()).orderByAsc(RunTask::getId));
            builder.append("## 失败任务日志（尾部）\n");
            boolean hasLog = false;
            for (RunTask task : tasks) {
                if (StrUtil.isNotBlank(task.getLogSegment())) {
                    builder.append("[任务 ").append(task.getTaskKey()).append(" / ").append(task.getPlugin())
                            .append("，退出码 ").append(StrUtil.toStr(task.getExitCode())).append("]\n");
                    builder.append(LogUtil.tailLines(task.getLogSegment(), properties.getAi().getLogTailLines()))
                            .append('\n');
                    hasLog = true;
                }
            }
            if (!hasLog) {
                builder.append("（无任务日志）\n");
            }
            appendBaseline(builder, run, failedStage);
        }
        appendVariables(builder, run);
        String prompt = builder.toString();
        int limit = properties.getAi().getMaxTokens() * 4;
        return prompt.length() > limit ? prompt.substring(0, limit) : prompt;
    }

    private void appendBaseline(StringBuilder builder, Run run, RunStage failedStage) {
        Run lastSuccess = runMapper.selectOne(Wrappers.<Run>lambdaQuery()
                .eq(Run::getPipelineId, run.getPipelineId())
                .eq(Run::getStatus, RunStatusEnum.SUCCESS.getCode())
                .ne(Run::getId, run.getId())
                .orderByDesc(Run::getCreateTime).last("limit 1"));
        if (lastSuccess == null) {
            return;
        }
        RunStage stage = runStageMapper.selectOne(Wrappers.<RunStage>lambdaQuery()
                .eq(RunStage::getRunId, lastSuccess.getId())
                .eq(RunStage::getStageKey, failedStage.getStageKey()).last("limit 1"));
        if (stage == null) {
            return;
        }
        List<RunTask> tasks = runTaskMapper.selectList(Wrappers.<RunTask>lambdaQuery()
                .eq(RunTask::getStageId, stage.getId()));
        String log = tasks.stream().map(RunTask::getLogSegment)
                .filter(StrUtil::isNotBlank).findFirst().orElse(null);
        builder.append("## 上一次成功运行的同阶段摘要\n");
        builder.append("运行id：").append(lastSuccess.getId()).append('\n');
        builder.append(StrUtil.isBlank(log) ? "（无日志）" : LogUtil.tailLines(log, 30)).append('\n');
    }

    private void appendVariables(StringBuilder builder, Run run) {
        if (run.getEnvId() == null) {
            return;
        }
        List<EnvVariable> variables = envVariableMapper.selectList(Wrappers.<EnvVariable>lambdaQuery()
                .eq(EnvVariable::getEnvId, run.getEnvId()));
        if (CollUtil.isEmpty(variables)) {
            return;
        }
        builder.append("## 环境变量（敏感值已脱敏）\n");
        for (EnvVariable variable : variables) {
            String value = FlagEnum.YES.getCode().equals(variable.getSecret())
                    ? "******" : cipherTemplate.decrypt(variable.getValueCipher());
            builder.append(variable.getKey()).append('=').append(StrUtil.toStr(value)).append('\n');
        }
    }

    private String template() {
        try {
            ClassPathResource resource = new ClassPathResource("prompts/failure-analyze.txt");
            return StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "请分析以下 CI/CD 运行失败原因，只输出 JSON。";
        }
    }
}
