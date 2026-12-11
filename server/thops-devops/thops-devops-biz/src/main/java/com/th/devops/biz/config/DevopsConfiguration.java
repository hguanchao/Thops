package com.th.devops.biz.config;

import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.redis.spring.RedisLockProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * CI/CD 业务配置
 */
@Configuration
@EnableConfigurationProperties(DevopsProperties.class)
public class DevopsConfiguration {

    /**
     * 阶段并行执行线程池：核心 4、队列 100，满则拒绝并提示
     *
     * @return 线程池
     */
    @Bean(name = "stageExecutor", destroyMethod = "shutdown")
    public ExecutorService stageExecutor() {
        ThreadFactory factory = new ThreadFactory() {
            private final AtomicInteger index = new AtomicInteger();

            @Override
            public Thread newThread(Runnable runnable) {
                Thread thread = new Thread(runnable, "thops-stage-" + index.incrementAndGet());
                thread.setDaemon(true);
                return thread;
            }
        };
        return new ThreadPoolExecutor(4, 4, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(100), factory, new ThreadPoolExecutor.AbortPolicy());
    }

    /**
     * 通知/归因等异步任务线程池，避免占用请求线程
     *
     * @return 线程池
     */
    @Bean(name = "devopsTaskExecutor")
    public ThreadPoolTaskExecutor devopsTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("thops-async-");
        executor.initialize();
        return executor;
    }

    /**
     * ShedLock 锁提供者，多实例定时任务只执行一次
     *
     * @param connectionFactory Redis 连接工厂
     * @return 锁提供者
     */
    @Bean
    public LockProvider lockProvider(RedisConnectionFactory connectionFactory) {
        return new RedisLockProvider(connectionFactory, "thops", "thops:shedlock:");
    }
}
