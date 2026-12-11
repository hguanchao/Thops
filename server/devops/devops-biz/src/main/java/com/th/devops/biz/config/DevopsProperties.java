package com.th.devops.biz.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * CI/CD 业务配置
 */
@Data
@ConfigurationProperties(prefix = "thops.devops")
public class DevopsProperties {

    /**
     * 网关地址，用于拼 webhook 与卡片回调链接
     */
    private String gatewayBaseUrl = "http://127.0.0.1:9100";

    /**
     * 回调 HMAC 密钥
     */
    private String callbackSecret = "thops-callback-secret";

    /**
     * 运行与日志保留天数
     */
    private Integer runRetainDays = 90;

    /**
     * 审计日志保留天数
     */
    private Integer auditRetainDays = 365;

    private Artifact artifact = new Artifact();

    private Gate gate = new Gate();

    private Jenkins jenkins = new Jenkins();

    private Git git = new Git();

    private Notify notify = new Notify();

    private Ai ai = new Ai();

    @Data
    public static class Artifact {
        /**
         * 每应用保留制品数
         */
        private Integer keep = 30;
    }

    @Data
    public static class Gate {
        /**
         * 门禁工具不可用策略 fail-closed / fail-open
         */
        private String unavailablePolicy = "fail-closed";

        /**
         * 发布观察窗口（分钟）
         */
        private Integer observeMinutes = 10;

        /**
         * Prometheus 地址，为空时发布门禁只看冒烟结果
         */
        private String prometheusUrl;
    }

    @Data
    public static class Jenkins {
        private String url = "http://127.0.0.1:8080";
        private String username = "admin";
        private String token;
        private String jobTemplate = "thopsPipeline";
        private Integer timeoutSeconds = 30;
    }

    @Data
    public static class Git {
        private Integer timeoutSeconds = 10;
    }

    @Data
    public static class Notify {
        /**
         * 重试退避秒数，逗号分隔
         */
        private String retryBackoff = "60,300,900";

        /**
         * 最大重试次数
         */
        private Integer maxRetry = 2;
    }

    @Data
    public static class Ai {
        private Integer timeoutSeconds = 30;
        private Integer retryTimes = 2;
        private Float failureRateThreshold = 50F;
        private Integer waitDurationSeconds = 30;
        /**
         * 日志截取行数
         */
        private Integer logTailLines = 200;
        /**
         * prompt token 上限
         */
        private Integer maxTokens = 8000;
    }
}
