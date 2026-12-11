package com.th.devops.api.dto.pipeline;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 流水线编排 DSL
 *
 * <p>画布与 DSL 双向转换，运行时整体快照到 dev_run.definition。
 */
@Data
@Schema(description = "流水线编排DSL")
public class PipelineDefinition {

    @Schema(description = "DSL版本")
    private Integer version = 1;

    @Schema(description = "流水线级变量")
    private List<VariableDef> variables = new ArrayList<>();

    @Schema(description = "阶段列表")
    private List<StageDef> stages = new ArrayList<>();
}
