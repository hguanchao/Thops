package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 项目保存
 */
@Data
@Schema(description = "项目")
public class ProjectDTO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "项目编码")
    @NotBlank(message = "项目编码不能为空")
    private String code;

    @Schema(description = "项目名称")
    @NotBlank(message = "项目名称不能为空")
    private String name;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "并发配额")
    private Integer maxConcurrency;

    @Schema(description = "制品大小上限(MB)")
    private Integer maxArtifactMb;
}
