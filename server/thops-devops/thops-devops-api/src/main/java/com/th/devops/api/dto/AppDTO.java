package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 应用录入
 */
@Data
@Schema(description = "应用")
public class AppDTO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "归属项目id")
    @NotNull(message = "归属项目不能为空")
    private Long projectId;

    @Schema(description = "应用编码，创建后不可修改")
    @NotBlank(message = "应用编码不能为空")
    @Pattern(regexp = "^[a-z][a-z0-9-]{2,31}$", message = "应用编码须以小写字母开头，仅含小写字母、数字与中划线，长度3~32")
    private String code;

    @Schema(description = "名称")
    @NotBlank(message = "应用名称不能为空")
    private String name;

    @Schema(description = "代码源id，可后补")
    private Long repoId;

    @Schema(description = "默认分支")
    private String defaultBranch;

    @Schema(description = "构建类型 1=Maven 2=Node 3=Dockerfile")
    @NotNull(message = "构建类型不能为空")
    private Integer buildType;

    @Schema(description = "负责人id")
    private Long ownerId;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "状态 1=启用 0=停用")
    private Integer status;
}
