package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 测试用例视图（含最近执行结果）
 */
@Data
@Schema(description = "测试用例")
public class TestCaseVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "应用id")
    private Long appId;

    @Schema(description = "编码")
    private String code;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "类型")
    private Integer type;

    @Schema(description = "优先级")
    private Integer priority;

    @Schema(description = "前置条件")
    private String preCondition;

    @Schema(description = "测试步骤")
    private String steps;

    @Schema(description = "预期结果")
    private String expected;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "最近执行结果 1=通过 2=失败 3=阻塞")
    private Integer lastResult;

    @Schema(description = "最近执行时间")
    private java.util.Date lastExecutedAt;
}
