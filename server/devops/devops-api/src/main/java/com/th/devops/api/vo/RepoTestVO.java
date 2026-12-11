package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 代码源连通性测试结果
 */
@Data
@Schema(description = "连通性测试结果")
public class RepoTestVO {

    @Schema(description = "是否通过")
    private Boolean passed;

    @Schema(description = "默认分支")
    private String defaultBranch;

    @Schema(description = "耗时毫秒")
    private Long latencyMs;

    @Schema(description = "失败原因")
    private String message;
}
