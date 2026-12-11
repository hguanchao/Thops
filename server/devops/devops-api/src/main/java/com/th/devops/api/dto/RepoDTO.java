package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 代码源录入
 */
@Data
@Schema(description = "代码源")
public class RepoDTO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "名称")
    @NotBlank(message = "名称不能为空")
    private String name;

    @Schema(description = "类型 1=GITHUB 2=GITEE 3=GITLAB")
    @NotNull(message = "代码源类型不能为空")
    private Integer type;

    @Schema(description = "服务地址，如 https://github.com")
    @NotBlank(message = "服务地址不能为空")
    private String url;

    @Schema(description = "AccessToken，编辑时留空表示不修改")
    private String token;

    @Schema(description = "默认分支")
    private String defaultBranch;

    @Schema(description = "备注")
    private String remark;
}
