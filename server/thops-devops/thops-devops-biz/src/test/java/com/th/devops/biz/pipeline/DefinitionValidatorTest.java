package com.th.devops.biz.pipeline;

import com.th.common.core.utils.JsonUtil;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import com.th.common.core.exception.ServiceException;
import com.th.devops.api.dto.pipeline.PipelineDefinition;
import com.th.devops.api.dto.pipeline.StageDef;
import com.th.devops.api.dto.pipeline.TaskDef;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DefinitionValidatorTest {

    @BeforeAll
    static void initJson() {
        new JsonUtil(JsonMapper.builder().build());
    }


    private final DefinitionValidator validator = new DefinitionValidator(new PluginRegistry(null, null, null));

    @Test
    void validPipeline() {
        StageDef checkout = stage("checkout", 1, 1);
        checkout.setTasks(List.of(task("t1", "git-checkout", Map.of())));
        StageDef build = stage("build", 2, 1);
        build.setDependsOn(List.of("checkout"));
        build.setTasks(List.of(task("t1", "maven-build", Map.of("goal", "package"))));
        PipelineDefinition definition = definition(checkout, build);
        assertDoesNotThrow(() -> validator.validate(definition));
    }

    @Test
    void rejectsCycle() {
        StageDef a = stage("a", 1, 1);
        a.setDependsOn(List.of("b"));
        a.setTasks(List.of(task("t1", "git-checkout", Map.of())));
        StageDef b = stage("b", 2, 1);
        b.setDependsOn(List.of("a"));
        b.setTasks(List.of(task("t1", "maven-build", Map.of("goal", "package"))));
        assertThrows(ServiceException.class, () -> validator.validate(definition(a, b)));
    }

    @Test
    void rejectsQualityOnPlatform() {
        StageDef quality = stage("quality", 5, 2);
        quality.setTasks(List.of(task("t1", "coverage-check", Map.of("reportPath", "jacoco.xml"))));
        assertThrows(ServiceException.class, () -> validator.validate(definition(quality)));
    }

    @Test
    void rejectsDeployWithoutEnv() {
        StageDef deploy = stage("deploy", 7, 2);
        deploy.setTasks(List.of(task("t1", "k8s-deploy", Map.of("workload", "app"))));
        assertThrows(ServiceException.class, () -> validator.validate(definition(deploy)));
    }

    private PipelineDefinition definition(StageDef... stages) {
        PipelineDefinition definition = new PipelineDefinition();
        definition.setStages(new ArrayList<>(List.of(stages)));
        return definition;
    }

    private StageDef stage(String key, int type, int executor) {
        StageDef stage = new StageDef();
        stage.setKey(key);
        stage.setName(key);
        stage.setType(type);
        stage.setExecutor(executor);
        stage.setDependsOn(new ArrayList<>());
        stage.setTasks(new ArrayList<>());
        return stage;
    }

    private TaskDef task(String key, String plugin, Map<String, Object> params) {
        TaskDef task = new TaskDef();
        task.setKey(key);
        task.setPlugin(plugin);
        task.setWith(params);
        task.setTimeout(300);
        return task;
    }
}
