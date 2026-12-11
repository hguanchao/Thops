package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 应用成员
 */
@Data
@Schema(description = "应用成员")
public class AppMemberDTO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "应用id")
    @NotNull(message = "应用不能为空")
    private Long appId;

    @Schema(description = "用户id")
    @NotNull(message = "用户不能为空")
    private Long userId;

    @Schema(description = "角色 OWNER/DEV/RELEASE")
    @NotBlank(message = "角色不能为空")
    private String role;
}
