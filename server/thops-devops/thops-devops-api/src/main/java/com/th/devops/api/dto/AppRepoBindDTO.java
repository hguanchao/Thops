package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 应用绑定代码源
 */
@Data
@Schema(description = "应用绑定代码源")
public class AppRepoBindDTO {

    @Schema(description = "应用id")
    @NotNull(message = "应用不能为空")
    private Long appId;

    @Schema(description = "代码源id，传空表示解绑")
    private Long repoId;
}
