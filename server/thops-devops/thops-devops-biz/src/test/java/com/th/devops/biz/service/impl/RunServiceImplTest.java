package com.th.devops.biz.service.impl;

import com.th.devops.api.dto.pipeline.PipelineDefinition;
import com.th.devops.api.dto.pipeline.StageDef;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.enums.EnvTypeEnum;
import com.th.devops.api.enums.StageTypeEnum;
import com.th.devops.api.enums.TriggerTypeEnum;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class RunServiceImplTest {

    @Test
    void manualEnvOverridesNonProdStagesOnly() {
        PipelineDefinition original = definition();
        PipelineDefinition result = RunServiceImpl.applyManualEnv(original, 99L,
                TriggerTypeEnum.MANUAL.getCode(), env(EnvTypeEnum.DEV.getCode()));

        assertEquals(99L, stage(result, StageTypeEnum.DEPLOY_NON_PROD).getEnvId());
        assertEquals(99L, stage(result, StageTypeEnum.INTEGRATION_TEST).getEnvId());
        assertEquals(10L, stage(result, StageTypeEnum.PRODUCTION_RELEASE).getEnvId());
        assertNull(stage(result, StageTypeEnum.BUILD).getEnvId());
        // 流水线定义快照不被修改，避免污染缓存
        assertEquals(1L, stage(original, StageTypeEnum.DEPLOY_NON_PROD).getEnvId());
    }

    @Test
    void nonManualTriggerKeepsDefinition() {
        PipelineDefinition original = definition();
        PipelineDefinition result = RunServiceImpl.applyManualEnv(original, 99L,
                TriggerTypeEnum.PUSH.getCode(), env(EnvTypeEnum.DEV.getCode()));
        assertSame(original, result);
    }

    @Test
    void prodEnvDoesNotOverrideNonProdStages() {
        PipelineDefinition original = definition();
        PipelineDefinition result = RunServiceImpl.applyManualEnv(original, 99L,
                TriggerTypeEnum.MANUAL.getCode(), env(EnvTypeEnum.PROD.getCode()));
        assertSame(original, result);
    }

    private AppEnv env(Integer type) {
        AppEnv env = new AppEnv();
        env.setId(99L);
        env.setType(type);
        return env;
    }

    private PipelineDefinition definition() {
        PipelineDefinition definition = new PipelineDefinition();
        definition.setStages(List.of(
                stage(StageTypeEnum.BUILD, null),
                stage(StageTypeEnum.DEPLOY_NON_PROD, 1L),
                stage(StageTypeEnum.INTEGRATION_TEST, 1L),
                stage(StageTypeEnum.PRODUCTION_RELEASE, 10L)));
        return definition;
    }

    private StageDef stage(StageTypeEnum type, Long envId) {
        StageDef stage = new StageDef();
        stage.setKey(type.name().toLowerCase());
        stage.setType(type.getCode());
        stage.setEnvId(envId);
        return stage;
    }

    private StageDef stage(PipelineDefinition definition, StageTypeEnum type) {
        return definition.getStages().stream()
                .filter(item -> type.getCode().equals(item.getType()))
                .findFirst().orElseThrow();
    }
}
