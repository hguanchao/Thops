package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Webhook 配置结果，密钥仅生成时展示一次
 */
@Data
@Schema(description = "Webhook配置")
public class WebhookVO {

    @Schema(description = "webhook地址")
    private String url;

    @Schema(description = "签名密钥，仅本次返回")
    private String secret;

    @Schema(description = "验证方式说明")
    private String verifyHint;
}
