package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 测试执行记录视图
 */
@Data
@Schema(description = "测试执行记录")
public class TestExecutionVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "用例id")
    private Long caseId;

    @Schema(description = "用例名称")
    private String caseName;

    @Schema(description = "运行id")
    private Long runId;

    @Schema(description = "结果")
    private Integer result;

    @Schema(description = "实际结果")
    private String actual;

    @Schema(description = "执行人")
    private Long executor;

    @Schema(description = "执行时间")
    private Date executedAt;

    @Schema(description = "耗时秒")
    private Integer duration;
}
