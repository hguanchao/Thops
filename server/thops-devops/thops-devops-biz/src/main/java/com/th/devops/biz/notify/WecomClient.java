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

import java.util.Map;

/**
 * 企业微信群机器人
 */
@Slf4j
@Component
public class WecomClient {

    private final RestClient client = HttpClientFactory.create(10);

    /**
     * 发送 markdown
     *
     * @param webhook webhook
     * @param secret  签名密钥，可空
     * @param content markdown
     */
    public void sendMarkdown(String webhook, String secret, String content) {
        String url = signedUrl(webhook, secret);
        Map<String, Object> body = Map.of("msgtype", "markdown", "markdown", Map.of("content", content));
        String response = client.post().uri(url).contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(String.class);
        check(response);
    }

    /**
     * 应用消息发送 markdown
     *
     * @param config     corpId/corpSecret/agentId
     * @param targetUser 接收人，| 分隔
     * @param content    markdown
     */
    public void sendAppMarkdown(Map<String, String> config, String targetUser, String content) {
        if (StrUtil.isBlank(config.get("agentId"))) {
            throw new IllegalStateException("企微应用消息缺少 agentId");
        }
        String token = accessToken(config.get("corpId"), config.get("corpSecret"));
        String url = "https://qyapi.weixin.qq.com/cgi-bin/message/send?access_token=" + urlEncode(token);
        Map<String, Object> body = Map.of(
                "touser", targetUser.replace(",", "|"),
                "msgtype", "markdown",
                "agentid", Integer.valueOf(config.get("agentId")),
                "markdown", Map.of("content", content),
                "safe", 0);
        String response = client.post().uri(url).contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(String.class);
        check(response);
    }

    /**
     * 应用消息发送审批模板卡片（带同意/拒绝按钮）
     *
     * @param config       corpId/corpSecret/agentId
     * @param targetUser   接收人，| 分隔
     * @param title        卡片标题
     * @param content      卡片内容
     * @param approveUrl   同意回调地址
     * @param rejectUrl    拒绝回调地址
     */
    public void sendAppApprovalCard(Map<String, String> config, String targetUser, String title,
                                    String content, String approveUrl, String rejectUrl) {
        if (StrUtil.isBlank(config.get("agentId"))) {
            throw new IllegalStateException("企微应用消息缺少 agentId");
        }
        String token = accessToken(config.get("corpId"), config.get("corpSecret"));
        String url = "https://qyapi.weixin.qq.com/cgi-bin/message/send?access_token=" + urlEncode(token);
        Map<String, Object> card = new java.util.LinkedHashMap<>();
        card.put("card_type", "text_notice");
        card.put("main_title", Map.of("title", title, "desc", StrUtil.toStr(content).replace("### ", "")));
        card.put("sub_title_text", "请及时处理审批");
        card.put("button_list", java.util.List.of(
                Map.of("type", 1, "url", StrUtil.isBlank(approveUrl) ? "" : approveUrl,
                        "text", "同意", "style", 1),
                Map.of("type", 1, "url", StrUtil.isBlank(rejectUrl) ? "" : rejectUrl,
                        "text", "拒绝", "style", 2)));
        Map<String, Object> body = Map.of(
                "touser", StrUtil.toStr(targetUser).replace(",", "|"),
                "msgtype", "template_card",
                "agentid", Integer.valueOf(config.get("agentId")),
                "template_card", card);
        String response = client.post().uri(url).contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(String.class);
        check(response);
    }

    private String accessToken(String corpId, String corpSecret) {
        if (StrUtil.isBlank(corpId) || StrUtil.isBlank(corpSecret)) {
            throw new IllegalStateException("企微应用消息缺少 corpId 或 corpSecret");
        }
        String url = "https://qyapi.weixin.qq.com/cgi-bin/gettoken?corpid=" + urlEncode(corpId)
                + "&corpsecret=" + urlEncode(corpSecret);
        String response = client.get().uri(url).retrieve().body(String.class);
        check(response);
        JsonNode node = JsonUtil.readTree(response);
        String token = node.path("access_token").isString() ? node.path("access_token").stringValue() : null;
        if (StrUtil.isBlank(token)) {
            throw new IllegalStateException("企微 access_token 获取失败");
        }
        return token;
    }

    private String urlEncode(String value) {
        return java.net.URLEncoder.encode(value == null ? "" : value, java.nio.charset.StandardCharsets.UTF_8);
    }

    private String signedUrl(String webhook, String secret) {
        if (StrUtil.isBlank(secret)) {
            return webhook;
        }
        long timestamp = System.currentTimeMillis() / 1000;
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
                throw new IllegalStateException("企业微信返回错误：" + code + " "
                        + (node.path("errmsg").isString() ? node.path("errmsg").stringValue() : ""));
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Parse WeCom response failed", e);
        }
    }
}
