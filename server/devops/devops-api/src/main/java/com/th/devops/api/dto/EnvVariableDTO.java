package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 环境变量保存
 */
@Data
@Schema(description = "环境变量")
public class EnvVariableDTO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "环境id")
    @NotNull(message = "环境不能为空")
    private Long envId;

    @Schema(description = "变量组编码，默认 default")
    private String groupCode;

    @Schema(description = "变量名")
    @NotBlank(message = "变量名不能为空")
    private String key;

    @Schema(description = "变量值，编辑敏感变量时留空表示不修改")
    private String value;

    @Schema(description = "是否敏感")
    private Integer secret;

    @Schema(description = "备注")
    private String remark;
}
