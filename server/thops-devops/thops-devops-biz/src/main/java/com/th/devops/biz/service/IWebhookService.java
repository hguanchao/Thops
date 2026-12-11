package com.th.devops.biz.service;

import java.util.Map;

/**
 * Webhook 接收
 */
public interface IWebhookService {

    /**
     * 处理 webhook 投递
     *
     * @param appCode 应用编码
     * @param headers 请求头，key 小写
     * @param body    原始报文
     * @return 触发的运行数
     */
    int handle(String appCode, Map<String, String> headers, String body);
}
