package com.th.common.core.config;

import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.SpringUtil;
import okhttp3.OkHttpClient;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/**
 * 核心工具自动配置
 */
@AutoConfiguration
@Import({SpringUtil.class, JsonUtil.class})
public class CoreAutoConfiguration {

    @Bean
    public OkHttpClient okHttpClient() {
        return new OkHttpClient.Builder().build();
    }
}
