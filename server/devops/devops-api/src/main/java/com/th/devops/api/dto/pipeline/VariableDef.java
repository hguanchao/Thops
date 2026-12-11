package com.th.devops.api.dto.pipeline;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 流水线变量定义
 */
@Data
@Schema(description = "流水线变量")
public class VariableDef {

    @Schema(description = "变量名")
    private String key;

    @Schema(description = "变量值")
    private String value;

    @Schema(description = "是否敏感，敏感值日志脱敏")
    private Boolean secret = false;
}
