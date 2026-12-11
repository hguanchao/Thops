package com.th.devops.biz.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 企微/钉钉机器人签名
 *
 * <p>两者规则一致：base64(HMAC-SHA256(secret, timestamp + "\n" + secret))。
 */
public final class ImSignUtil {

    private ImSignUtil() {
    }

    /**
     * 计算签名
     *
     * @param secret    密钥
     * @param timestamp 秒级时间戳
     * @return URL 编码后的签名
     */
    public static String sign(String secret, long timestamp) {
        try {
            String content = timestamp + "\n" + secret;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
            return URLEncoder.encode(Base64.getEncoder().encodeToString(digest), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("IM签名失败", e);
        }
    }
}
