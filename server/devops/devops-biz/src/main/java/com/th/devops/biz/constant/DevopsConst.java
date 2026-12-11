package com.th.devops.biz.constant;

/**
 * CI/CD 业务常量
 */
public interface DevopsConst {

    String CACHE_PREFIX = "thops:devops:";

    String REPO_CACHE_PREFIX = CACHE_PREFIX + "repo:";

    String WEBHOOK_DEDUP_PREFIX = CACHE_PREFIX + "wh:";

    String QUOTA_KEY_PREFIX = CACHE_PREFIX + "quota:";

    String LOCK_PREFIX = CACHE_PREFIX + "lock:";

    /**
     * webhook 去重窗口（秒）
     */
    long WEBHOOK_DEDUP_SECONDS = 24 * 3600L;

    /**
     * 单个日志段最大字节数
     */
    int LOG_SEGMENT_MAX_BYTES = 200 * 1024;

    /**
     * 回调时间戳偏移上限（秒）
     */
    long CALLBACK_TS_WINDOW_SECONDS = 300L;

    /**
     * 审批默认超时（小时）
     */
    int APPROVAL_TIMEOUT_HOURS = 24;

    /**
     * 运行轮询兜底阈值（秒）
     */
    long RECONCILE_STALE_SECONDS = 120L;

    /**
     * 运行轮询判失败阈值（秒）
     */
    long RECONCILE_FAIL_SECONDS = 600L;
}
