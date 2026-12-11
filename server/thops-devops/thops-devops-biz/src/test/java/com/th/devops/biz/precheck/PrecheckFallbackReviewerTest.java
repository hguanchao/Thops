package com.th.devops.biz.precheck;

import com.th.devops.api.dto.pipeline.PipelineDefinition;
import com.th.devops.api.dto.pipeline.StageDef;
import com.th.devops.api.dto.pipeline.TaskDef;
import com.th.devops.api.dto.pipeline.VariableDef;
import com.th.devops.biz.git.CodeDiff;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrecheckFallbackReviewerTest {

    @Test
    void passesCleanDiffAndPipeline() {
        PrecheckResult result = PrecheckFallbackReviewer.review(definition("echo ok"),
                new CodeDiff(null, "head", List.of(new CodeDiff.FileDiff("src/A.java", "+class A {}"))));
        assertTrue(result.isPassed());
    }

    @Test
    void failsSensitiveFile() {
        PrecheckResult result = PrecheckFallbackReviewer.review(definition("echo ok"),
                new CodeDiff(null, "head", List.of(new CodeDiff.FileDiff(".env", "+TOKEN=abc"))));
        assertFalse(result.isPassed());
        assertTrue(result.getFindings().stream().anyMatch(item -> item.getIssue().contains("敏感文件")));
    }

    @Test
    void failsDangerousScript() {
        PrecheckResult result = PrecheckFallbackReviewer.review(definition("rm -rf /tmp/*"), null);
        assertFalse(result.isPassed());
    }

    @Test
    void warnsPlaintextSecretVariable() {
        PipelineDefinition definition = definition("echo ok");
        VariableDef variable = new VariableDef();
        variable.setKey("TOKEN");
        variable.setValue("secret-value");
        variable.setSecret(true);
        definition.setVariables(List.of(variable));
        PrecheckResult result = PrecheckFallbackReviewer.review(definition, null);
        assertTrue(result.isPassed());
        assertTrue(result.getFindings().stream().anyMatch(item -> item.getIssue().contains("敏感变量")));
    }

    private PipelineDefinition definition(String script) {
        TaskDef task = new TaskDef();
        task.setKey("t1");
        task.setPlugin("shell");
        task.setWith(Map.of("script", script));
        StageDef stage = new StageDef();
        stage.setKey("precheck");
        stage.setTasks(List.of(task));
        PipelineDefinition definition = new PipelineDefinition();
        definition.setStages(List.of(stage));
        return definition;
    }
}
