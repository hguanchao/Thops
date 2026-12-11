package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 项目查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ProjectQuery extends Query {

    @Schema(description = "编码")
    private String code;

    @Schema(description = "名称")
    private String name;
}
