package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 测试用例查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "测试用例查询")
public class TestCaseQuery extends Query {

    @Schema(description = "应用id")
    private Long appId;

    @Schema(description = "名称或编码关键字")
    private String keyword;

    @Schema(description = "类型")
    private Integer type;

    @Schema(description = "状态")
    private Integer status;
}
