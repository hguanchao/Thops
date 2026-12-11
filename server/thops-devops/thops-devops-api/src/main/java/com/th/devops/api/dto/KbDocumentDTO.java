package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 知识库文档保存
 */
@Data
@Schema(description = "知识库文档")
public class KbDocumentDTO {

    @Schema(description = "id")
    private Long id;

    @NotBlank(message = "标题不能为空")
    @Schema(description = "标题")
    private String title;

    @Schema(description = "分类")
    private String category;

    @NotBlank(message = "内容不能为空")
    @Schema(description = "文档内容")
    private String content;

    @Schema(description = "来源")
    private String source;

    @Schema(description = "是否启用")
    private Integer enabled;
}
