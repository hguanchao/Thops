package com.th.devops.biz.executor;

/**
 * 平台执行器统一接口
 */
public interface StepExecutor {

    /**
     * 是否支持该插件
     *
     * @param plugin 插件编码
     * @return 是否支持
     */
    boolean support(String plugin);

    /**
     * 执行
     *
     * @param context 上下文
     * @return 结果
     */
    StepResult execute(StepContext context);
}
