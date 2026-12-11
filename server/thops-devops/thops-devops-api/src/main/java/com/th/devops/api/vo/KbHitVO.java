package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 知识检索命中片段
 */
@Data
@Schema(description = "知识命中片段")
public class KbHitVO {

    @Schema(description = "文档id")
    private Long documentId;

    @Schema(description = "文档标题")
    private String title;

    @Schema(description = "切块序号")
    private Integer chunkIndex;

    @Schema(description = "切块内容")
    private String content;

    @Schema(description = "相关度")
    private Double rank;
}
