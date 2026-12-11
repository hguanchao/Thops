package com.th.devops.api.dto;

import com.th.devops.api.dto.pipeline.PipelineDefinition;
import com.th.devops.api.dto.pipeline.TriggerRule;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 流水线保存
 */
@Data
@Schema(description = "流水线")
public class PipelineDTO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "应用id")
    @NotNull(message = "应用不能为空")
    private Long appId;

    @Schema(description = "流水线编码")
    @NotBlank(message = "流水线编码不能为空")
    private String code;

    @Schema(description = "名称")
    @NotBlank(message = "流水线名称不能为空")
    private String name;

    @Schema(description = "状态 1=启用 0=停用")
    private Integer status;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "触发规则")
    private List<TriggerRule> triggers;

    @Schema(description = "编排DSL")
    @NotNull(message = "编排内容不能为空")
    private PipelineDefinition definition;

    @Schema(description = "版本备注")
    private String remark;
}
