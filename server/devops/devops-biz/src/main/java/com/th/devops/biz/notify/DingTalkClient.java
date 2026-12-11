package com.th.devops.biz.notify;

import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.StrUtil;
import com.th.devops.biz.util.HttpClientFactory;
import com.th.devops.biz.util.ImSignUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

/**
 * 钉钉群机器人
 */
@Slf4j
@Component
public class DingTalkClient {

    private final RestClient client = HttpClientFactory.create(10);

    /**
     * 发送 markdown
     *
     * @param webhook webhook
     * @param secret  签名密钥，可空
     * @param title   标题
     * @param text    内容
     */
    public void sendMarkdown(String webhook, String secret, String title, String text) {
        Map<String, Object> body = Map.of("msgtype", "markdown",
                "markdown", Map.of("title", title, "text", text));
        send(webhook, secret, body);
    }

    /**
     * 发送 ActionCard（审批按钮）
     *
     * @param webhook webhook
     * @param secret  签名密钥
     * @param title   标题
     * @param text    内容
     * @param buttons 按钮
     */
    public void sendActionCard(String webhook, String secret, String title, String text,
                               List<Map<String, String>> buttons) {
        Map<String, Object> body = Map.of("msgtype", "actionCard",
                "actionCard", Map.of("title", title, "text", text, "btnOrientation", "0", "btns", buttons));
        send(webhook, secret, body);
    }

    private void send(String webhook, String secret, Map<String, Object> body) {
        String url = signedUrl(webhook, secret);
        String response = client.post().uri(url).contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(String.class);
        check(response);
    }

    private String signedUrl(String webhook, String secret) {
        if (StrUtil.isBlank(secret)) {
            return webhook;
        }
        long timestamp = System.currentTimeMillis();
        String sign = ImSignUtil.sign(secret, timestamp);
        return webhook + (webhook.contains("?") ? "&" : "?") + "timestamp=" + timestamp + "&sign=" + sign;
    }

    private void check(String response) {
        if (StrUtil.isBlank(response)) {
            return;
        }
        try {
            JsonNode node = JsonUtil.readTree(response);
            int code = node.path("errcode").isNumber() ? node.path("errcode").intValue() : 0;
            if (code != 0) {
                throw new IllegalStateException("钉钉返回错误：" + code + " "
                        + (node.path("errmsg").isString() ? node.path("errmsg").stringValue() : ""));
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Parse DingTalk response failed", e);
        }
    }
}
