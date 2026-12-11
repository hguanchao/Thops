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

    /**
     * 工作通知发送 markdown
     *
     * @param config     appKey/appSecret/agentId
     * @param targetUser 接收人，逗号分隔
     * @param title      标题
     * @param text       内容
     */
    public void sendWorkNoticeMarkdown(Map<String, String> config, String targetUser, String title, String text) {
        Map<String, Object> msg = Map.of("msgtype", "markdown",
                "markdown", Map.of("title", title, "text", text));
        sendWorkNotice(config, targetUser, msg);
    }

    /**
     * 工作通知发送 ActionCard
     *
     * @param config     appKey/appSecret/agentId
     * @param targetUser 接收人，逗号分隔
     * @param title      标题
     * @param text       内容
     * @param buttons    按钮
     */
    public void sendWorkNoticeActionCard(Map<String, String> config, String targetUser, String title, String text,
                                         List<Map<String, String>> buttons) {
        List<Map<String, String>> actionButtons = buttons.stream()
                .map(item -> Map.of("title", item.getOrDefault("title", ""),
                        "action_url", item.getOrDefault("actionURL", "")))
                .toList();
        Map<String, Object> msg = Map.of("msgtype", "action_card",
                "action_card", Map.of("title", title, "text", text,
                        "btn_json_list", actionButtons, "btn_orientation", "0"));
        sendWorkNotice(config, targetUser, msg);
    }

    private void sendWorkNotice(Map<String, String> config, String targetUser, Map<String, Object> msg) {
        if (StrUtil.isBlank(config.get("agentId"))) {
            throw new IllegalStateException("钉钉工作通知缺少 agentId");
        }
        String token = accessToken(config.get("appKey"), config.get("appSecret"));
        String url = "https://oapi.dingtalk.com/topapi/message/corpconversation/asyncsend_v2?access_token="
                + urlEncode(token);
        Map<String, Object> body = Map.of(
                "agent_id", Integer.valueOf(config.get("agentId")),
                "userid_list", targetUser,
                "msg", msg);
        String response = client.post().uri(url).contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(String.class);
        check(response);
    }

    private String accessToken(String appKey, String appSecret) {
        if (StrUtil.isBlank(appKey) || StrUtil.isBlank(appSecret)) {
            throw new IllegalStateException("钉钉工作通知缺少 appKey 或 appSecret");
        }
        String url = "https://oapi.dingtalk.com/gettoken?appkey=" + urlEncode(appKey)
                + "&appsecret=" + urlEncode(appSecret);
        String response = client.get().uri(url).retrieve().body(String.class);
        check(response);
        JsonNode node = JsonUtil.readTree(response);
        String token = node.path("access_token").isString() ? node.path("access_token").stringValue() : null;
        if (StrUtil.isBlank(token)) {
            throw new IllegalStateException("钉钉 access_token 获取失败");
        }
        return token;
    }

    private String urlEncode(String value) {
        return java.net.URLEncoder.encode(value == null ? "" : value, java.nio.charset.StandardCharsets.UTF_8);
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
