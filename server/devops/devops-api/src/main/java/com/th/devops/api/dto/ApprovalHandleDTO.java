package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 审批处理
 */
@Data
@Schema(description = "审批处理")
public class ApprovalHandleDTO {

    @Schema(description = "审批id")
    @NotNull(message = "审批id不能为空")
    private Long id;

    @Schema(description = "动作 approve/reject")
    @NotBlank(message = "动作不能为空")
    private String action;

    @Schema(description = "意见")
    private String comment;
}
