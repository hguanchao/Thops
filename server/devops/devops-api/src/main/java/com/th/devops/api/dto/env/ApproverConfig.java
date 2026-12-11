package com.th.devops.api.dto.env;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.List;

/**
 * 审批流配置项
 */
@Data
@Schema(description = "审批流配置")
public class ApproverConfig {

    @NotBlank(message = "审批人类型不能为空")
    @Pattern(regexp = "USER|ROLE", message = "审批人类型只能是 USER 或 ROLE")
    @Schema(description = "类型 USER/ROLE")
    private String type;

    @NotEmpty(message = "审批人 ID 不能为空")
    @Schema(description = "用户或角色id")
    private List<Long> ids;
}
