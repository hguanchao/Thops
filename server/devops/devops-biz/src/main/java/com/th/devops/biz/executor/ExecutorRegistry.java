package com.th.devops.biz.executor;

import com.th.common.core.exception.ServiceException;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 按插件编码路由执行器
 */
@Component
public class ExecutorRegistry {

    private final List<StepExecutor> executors;

    public ExecutorRegistry(List<StepExecutor> executors) {
        this.executors = executors;
    }

    /**
     * 取执行器
     *
     * @param plugin 插件编码
     * @return 执行器
     */
    public StepExecutor get(String plugin) {
        return executors.stream().filter(executor -> executor.support(plugin)).findFirst()
                .orElseThrow(() -> new ServiceException("插件[" + plugin + "]没有可用的平台执行器"));
    }

    /**
     * 是否存在执行器
     *
     * @param plugin 插件编码
     * @return 是否存在
     */
    public boolean supports(String plugin) {
        return executors.stream().anyMatch(executor -> executor.support(plugin));
    }
}
