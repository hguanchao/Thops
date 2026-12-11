package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 知识库文档查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "知识库文档查询")
public class KbDocumentQuery extends Query {

    @Schema(description = "标题关键字")
    private String keyword;

    @Schema(description = "分类")
    private String category;
}
