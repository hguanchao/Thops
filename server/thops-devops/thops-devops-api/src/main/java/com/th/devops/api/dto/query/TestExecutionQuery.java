package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 测试执行记录查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "测试执行查询")
public class TestExecutionQuery extends Query {

    @Schema(description = "用例id")
    private Long caseId;

    @Schema(description = "运行id")
    private Long runId;

    @Schema(description = "结果")
    private Integer result;
}
