package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

/**
 * 部署目标保存
 */
@Data
@Schema(description = "部署目标")
public class DeployTargetDTO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "环境id")
    @NotNull(message = "环境不能为空")
    private Long envId;

    @Schema(description = "名称")
    @NotBlank(message = "名称不能为空")
    private String name;

    @Schema(description = "类型 1=SSH 2=DOCKER 3=K8S")
    @NotNull(message = "目标类型不能为空")
    private Integer type;

    @Schema(description = "配置，敏感字段加密存储")
    private Map<String, Object> config;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "状态")
    private Integer status;
}
