package com.th.devops.biz.precheck;

import com.th.common.core.utils.StrUtil;
import com.th.devops.api.dto.pipeline.PipelineDefinition;
import com.th.devops.api.dto.pipeline.StageDef;
import com.th.devops.api.dto.pipeline.TaskDef;
import com.th.devops.api.dto.pipeline.VariableDef;
import com.th.devops.biz.git.CodeDiff;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * AI 不可用时的内置预检规则
 */
public final class PrecheckFallbackReviewer {

    private static final List<String> SENSITIVE_FILE_HINTS = List.of(
            ".env", "id_rsa", "id_dsa", "id_ecdsa", "id_ed25519", ".pem", ".p12", ".key",
            "credentials", "secret.yml", "secrets.yml", "secret.yaml", "secrets.yaml");
    private static final List<String> SECRET_MARKERS = List.of(
            "BEGIN RSA PRIVATE KEY", "BEGIN OPENSSH PRIVATE KEY", "BEGIN EC PRIVATE KEY",
            "AKIA", "ghp_", "glpat-", "sk-");
    private static final List<String> DANGEROUS_SCRIPT = List.of(
            "rm -rf /", "mkfs", "dd if=", "| sh", "| bash", "chmod 777", ":(){");

    private PrecheckFallbackReviewer() {
    }

    /**
     * 执行兜底审查
     *
     * @param definition 流水线定义
     * @param diff       代码 diff
     * @return 结果
     */
    public static PrecheckResult review(PipelineDefinition definition, CodeDiff diff) {
        List<PrecheckResult.Finding> findings = new ArrayList<>();
        reviewDiff(diff, findings);
        reviewPipeline(definition, findings);
        PrecheckResult result = new PrecheckResult();
        boolean high = findings.stream().anyMatch(item ->
                String.valueOf(item.getIssue()).contains("高风险"));
        result.setPassed(!high);
        result.setFindings(findings);
        if (high) {
            result.setSeverity("HIGH");
            result.setSummary("内置兜底审查发现 " + findings.size() + " 项问题，其中包含高风险项");
        } else {
            result.setSeverity(findings.isEmpty() ? "LOW" : "MEDIUM");
            result.setSummary(findings.isEmpty() ? "内置兜底审查通过" : "内置兜底审查发现 " + findings.size() + " 项提示");
        }
        return result;
    }

    private static void reviewDiff(CodeDiff diff, List<PrecheckResult.Finding> findings) {
        if (diff == null || diff.files() == null) {
            return;
        }
        for (CodeDiff.FileDiff file : diff.files()) {
            String path = StrUtil.toStr(file.path()).toLowerCase(Locale.ROOT);
            if (SENSITIVE_FILE_HINTS.stream().anyMatch(path::contains)) {
                add(findings, file.path(), "高风险：变更涉及敏感文件", "确认文件中不含凭据，或改为加密/环境变量注入");
            }
            String patch = file.patch();
            if (patch == null) {
                continue;
            }
            for (String marker : SECRET_MARKERS) {
                if (patch.contains(marker)) {
                    add(findings, file.path(), "高风险：diff 疑似包含密钥或 Token", "移除明文凭据并轮换已泄露的密钥");
                    break;
                }
            }
        }
    }

    private static void reviewPipeline(PipelineDefinition definition, List<PrecheckResult.Finding> findings) {
        if (definition == null) {
            return;
        }
        if (definition.getVariables() != null) {
            for (VariableDef variable : definition.getVariables()) {
                if (Boolean.TRUE.equals(variable.getSecret()) && StrUtil.isNotBlank(variable.getValue())) {
                    add(findings, "pipeline", "中风险：敏感变量值明文写入流水线定义",
                            "建议将敏感变量迁移到环境变量或凭据管理");
                }
            }
        }
        if (definition.getStages() == null) {
            return;
        }
        for (StageDef stage : definition.getStages()) {
            if (stage.getTasks() == null) {
                continue;
            }
            for (TaskDef task : stage.getTasks()) {
                Map<String, Object> params = task.getWith();
                if (params == null) {
                    continue;
                }
                String script = params.get("script") == null ? null : String.valueOf(params.get("script"));
                if (StrUtil.isBlank(script)) {
                    continue;
                }
                String lower = script.toLowerCase(Locale.ROOT);
                for (String pattern : DANGEROUS_SCRIPT) {
                    if (lower.contains(pattern)) {
                        add(findings, stage.getKey() + "/" + task.getKey(),
                                "高风险：脚本包含危险命令 " + pattern, "收敛脚本权限并改为白名单命令");
                        break;
                    }
                }
            }
        }
    }

    private static void add(List<PrecheckResult.Finding> findings, String file, String issue, String suggestion) {
        boolean exists = findings.stream().anyMatch(item ->
                StrUtil.toStr(item.getFile()).equals(file) && StrUtil.toStr(item.getIssue()).equals(issue));
        if (exists) {
            return;
        }
        PrecheckResult.Finding finding = new PrecheckResult.Finding();
        finding.setFile(file);
        finding.setIssue(issue);
        finding.setSuggestion(suggestion);
        findings.add(finding);
    }
}
