package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 知识库文档视图
 */
@Data
@Schema(description = "知识库文档")
public class KbDocumentVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "标题")
    private String title;

    @Schema(description = "分类")
    private String category;

    @Schema(description = "来源")
    private String source;

    @Schema(description = "是否启用")
    private Integer enabled;

    @Schema(description = "切块数")
    private Integer chunkCount;

    @Schema(description = "创建时间")
    private Date createTime;
}
