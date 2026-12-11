package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 测试用例保存
 */
@Data
@Schema(description = "测试用例")
public class TestCaseDTO {

    @Schema(description = "id")
    private Long id;

    @NotNull(message = "应用id不能为空")
    @Schema(description = "应用id")
    private Long appId;

    @NotBlank(message = "用例编码不能为空")
    @Schema(description = "用例编码")
    private String code;

    @NotBlank(message = "用例名称不能为空")
    @Schema(description = "用例名称")
    private String name;

    @Schema(description = "类型 1=功能 2=接口 3=性能")
    private Integer type;

    @Schema(description = "优先级 1=高 2=中 3=低")
    private Integer priority;

    @Schema(description = "前置条件")
    private String preCondition;

    @Schema(description = "测试步骤")
    private String steps;

    @Schema(description = "预期结果")
    private String expected;

    @Schema(description = "状态 1=启用 0=停用")
    private Integer status;
}
