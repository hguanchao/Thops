package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 测试执行结果提交
 */
@Data
@Schema(description = "测试执行提交")
public class TestExecuteDTO {

    @NotNull(message = "用例id不能为空")
    @Schema(description = "用例id")
    private Long caseId;

    @NotNull(message = "执行结果不能为空")
    @Schema(description = "结果 1=通过 2=失败 3=阻塞")
    private Integer result;

    @Schema(description = "关联运行id")
    private Long runId;

    @Schema(description = "实际结果说明")
    private String actual;

    @Schema(description = "执行耗时秒")
    private Integer duration;
}
