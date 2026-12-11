package com.th.devops.biz.util;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * HTTP 客户端构造
 */
public final class HttpClientFactory {

    private HttpClientFactory() {
    }

    /**
     * 创建带超时的 RestClient
     *
     * @param timeoutSeconds 超时秒数
     * @return RestClient
     */
    public static RestClient create(int timeoutSeconds) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(timeoutSeconds));
        factory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
        return RestClient.builder().requestFactory(factory).build();
    }
}
