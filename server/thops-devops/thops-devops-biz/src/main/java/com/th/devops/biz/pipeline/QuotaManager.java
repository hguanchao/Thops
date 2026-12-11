package com.th.devops.biz.pipeline;

import com.th.devops.biz.constant.DevopsConst;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RSemaphore;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

/**
 * 项目并发配额
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class QuotaManager {

    private final RedissonClient redissonClient;

    /**
     * 尝试获取一个配额
     *
     * @param projectId 项目id
     * @param permits   配额上限
     * @return 是否获取成功；Redis 不可用时放行
     */
    public boolean tryAcquire(Long projectId, int permits) {
        try {
            RSemaphore semaphore = redissonClient.getSemaphore(DevopsConst.QUOTA_KEY_PREFIX + projectId);
            semaphore.trySetPermits(Math.max(permits, 1));
            return semaphore.tryAcquire();
        } catch (Exception e) {
            log.warn("Quota acquire failed, fallback to run, projectId={}", projectId, e);
            return true;
        }
    }

    /**
     * 释放配额
     *
     * @param projectId 项目id
     */
    public void release(Long projectId) {
        try {
            redissonClient.getSemaphore(DevopsConst.QUOTA_KEY_PREFIX + projectId).release();
        } catch (Exception e) {
            log.warn("Quota release failed, projectId={}", projectId, e);
        }
    }
}
