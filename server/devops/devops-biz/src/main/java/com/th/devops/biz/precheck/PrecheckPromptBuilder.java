package com.th.devops.biz.precheck;

import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.StrUtil;
import com.th.devops.api.dto.pipeline.PipelineDefinition;
import com.th.devops.api.dto.pipeline.VariableDef;
import com.th.devops.api.entity.Run;
import com.th.devops.biz.git.CodeDiff;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

import java.nio.charset.StandardCharsets;

/**
 * 预检 AI 审查 Prompt
 */
@Component
public class PrecheckPromptBuilder {

    private static final int MAX_DIFF_CHARS = 20000;
    private static final int MAX_DEFINITION_CHARS = 8000;

    /**
     * 构造预检 prompt
     *
     * @param run        运行
     * @param definition 流水线定义
     * @param diff       代码 diff
     * @return prompt
     */
    public String build(Run run, PipelineDefinition definition, CodeDiff diff) {
        StringBuilder builder = new StringBuilder(template()).append("\n\n");
        builder.append("## 运行信息\n");
        builder.append("分支：").append(StrUtil.toStr(run.getBranch())).append('\n');
        builder.append("基线：").append(StrUtil.toStr(run.getBaseSha())).append('\n');
        builder.append("提交：").append(StrUtil.toStr(run.getCommitSha())).append('\n');
        builder.append("\n## 代码 diff\n");
        String diffText = renderDiff(diff);
        builder.append(diffText.length() > MAX_DIFF_CHARS
                ? diffText.substring(0, MAX_DIFF_CHARS) + "\n...[diff 已截断]\n" : diffText);
        builder.append("\n## 流水线配置\n");
        String definitionText = renderDefinition(definition);
        builder.append(definitionText.length() > MAX_DEFINITION_CHARS
                ? definitionText.substring(0, MAX_DEFINITION_CHARS) + "\n...[配置已截断]\n" : definitionText);
        return builder.toString();
    }

    private String renderDiff(CodeDiff diff) {
        if (diff == null || diff.files() == null || diff.files().isEmpty()) {
            return "（未获取到代码 diff）\n";
        }
        StringBuilder builder = new StringBuilder();
        for (CodeDiff.FileDiff file : diff.files()) {
            builder.append("### ").append(StrUtil.toStr(file.path())).append('\n');
            builder.append(StrUtil.toStr(file.patch())).append('\n');
        }
        return builder.toString();
    }

    private String renderDefinition(PipelineDefinition definition) {
        if (definition == null) {
            return "（流水线配置为空）";
        }
        if (definition.getVariables() != null) {
            for (VariableDef variable : definition.getVariables()) {
                if (Boolean.TRUE.equals(variable.getSecret()) && StrUtil.isNotBlank(variable.getValue())) {
                    variable.setValue("******");
                }
            }
        }
        return JsonUtil.toJson(definition);
    }

    private String template() {
        try {
            ClassPathResource resource = new ClassPathResource("prompts/precheck-review.txt");
            return StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "你是 CI/CD 预检审查员，只输出 JSON。";
        }
    }
}
