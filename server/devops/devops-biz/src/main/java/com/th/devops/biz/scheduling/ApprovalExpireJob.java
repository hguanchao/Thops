package com.th.devops.biz.scheduling;

import com.th.devops.biz.service.IApprovalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 审批过期扫描
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApprovalExpireJob {

    private final IApprovalService approvalService;

    /**
     * 每 10 分钟扫描一次过期审批
     */
    @Scheduled(fixedDelay = 600000)
    @SchedulerLock(name = "thopsApprovalExpire", lockAtMostFor = "PT5M", lockAtLeastFor = "PT10S")
    public void expire() {
        try {
            approvalService.expire();
        } catch (Exception e) {
            log.error("Approval expire job failed", e);
        }
    }
}
