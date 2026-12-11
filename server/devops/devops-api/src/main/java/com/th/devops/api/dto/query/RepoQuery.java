package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 代码源查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RepoQuery extends Query {

    @Schema(description = "名称")
    private String name;

    @Schema(description = "类型")
    private Integer type;
}
