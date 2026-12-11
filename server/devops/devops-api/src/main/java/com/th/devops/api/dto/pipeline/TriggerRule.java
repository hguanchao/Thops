package com.th.devops.api.dto.pipeline;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 触发规则
 */
@Data
@Schema(description = "流水线触发规则")
public class TriggerRule {

    @Schema(description = "事件类型 1=PUSH 2=MR 4=TAG")
    private Integer eventType;

    @Schema(description = "分支通配，如 feature/*")
    private String branchPattern;

    @Schema(description = "路径过滤，如 src/**，为空不过滤")
    private String pathFilter;
}
