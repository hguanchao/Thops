package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 知识问答请求
 */
@Data
@Schema(description = "知识问答")
public class KbAskDTO {

    @NotBlank(message = "问题不能为空")
    @Schema(description = "问题")
    private String question;

    @Schema(description = "分类过滤")
    private String category;

    @Schema(description = "召回条数，默认5")
    private Integer topK;
}
