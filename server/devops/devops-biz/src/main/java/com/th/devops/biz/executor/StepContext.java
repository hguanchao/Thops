package com.th.devops.biz.executor;

import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 执行上下文
 */
@Data
public class StepContext {

    private Long appId;

    private Long runId;

    private Long releaseId;

    /**
     * 镜像地址（不含tag）
     */
    private String image;

    /**
     * 镜像tag
     */
    private String tag;

    /**
     * 部署目标配置（已解密）
     */
    private Map<String, Object> targetConfig = new HashMap<>();

    /**
     * 应用-环境部署参数
     */
    private Map<String, Object> deployParams = new HashMap<>();

    /**
     * 任务参数
     */
    private Map<String, Object> taskParams = new HashMap<>();

    /**
     * 环境变量，部署时注入
     */
    private Map<String, String> envVars = new HashMap<>();

    /**
     * 发布策略 1=滚动 2=重启
     */
    private Integer strategy;

    /**
     * 日志脱敏值
     */
    private List<String> sensitiveValues = new ArrayList<>();

    /**
     * 输出日志
     */
    private List<String> logs = new ArrayList<>();

    /**
     * 追加日志，敏感值统一替换
     *
     * @param line 行
     */
    public void log(String line) {
        if (line == null) {
            return;
        }
        String safe = line;
        for (String secret : sensitiveValues) {
            if (secret != null && !secret.isEmpty()) {
                safe = safe.replace(secret, "******");
            }
        }
        logs.add(safe);
    }
}
