package com.th.devops.biz;

import com.th.common.core.constant.SysConst;
import com.th.common.web.annotation.CloudApplication;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.boot.SpringApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * CI/CD 业务服务启动类
 */
@CloudApplication
@EnableFeignClients({SysConst.BASE_PACKAGES})
@EnableAsync
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "PT10M")
@MapperScan("com.th.devops.biz.mapper")
public class DevopsApplication {

    public static void main(String[] args) {
        SpringApplication.run(DevopsApplication.class, args);
    }
}
