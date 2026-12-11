package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 连接测试结果
 */
@Data
@Schema(description = "连接测试结果")
public class ConnectTestVO {

    @Schema(description = "是否通过")
    private Boolean passed;

    @Schema(description = "耗时毫秒")
    private Long latencyMs;

    @Schema(description = "消息")
    private String message;
}
