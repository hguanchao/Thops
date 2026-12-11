package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * AI 归因反馈
 */
@Data
@Schema(description = "AI反馈")
public class AiFeedbackDTO {

    @Schema(description = "归因id")
    @NotNull(message = "归因id不能为空")
    private Long id;

    @Schema(description = "1=有用 2=无用")
    @NotNull(message = "反馈不能为空")
    private Integer feedback;
}
