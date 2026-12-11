package com.th.devops.biz.util;

import com.th.common.core.utils.StrUtil;

import java.util.Locale;
import java.util.Map;

/**
 * 敏感信息掩码工具
 */
public final class MaskUtil {

    private MaskUtil() {
    }

    /**
     * Token 掩码：只保留末 4 位
     *
     * @param token 明文
     * @return 掩码
     */
    public static String maskToken(String token) {
        if (StrUtil.isBlank(token)) {
            return "****";
        }
        if (token.length() <= 4) {
            return "****";
        }
        return "****" + token.substring(token.length() - 4);
    }

    /**
     * 统一敏感值掩码
     *
     * @return ******
     */
    public static String maskSecret() {
        return "******";
    }

    /**
     * 按字段名判断是否敏感
     *
     * @param key 字段名
     * @return 是否敏感
     */
    public static boolean isSensitiveKey(String key) {
        if (key == null) {
            return false;
        }
        String lower = key.toLowerCase(Locale.ROOT);
        return lower.contains("password") || lower.contains("passwd") || lower.contains("secret")
                || lower.contains("token") || lower.contains("privatekey") || lower.contains("private_key")
                || lower.contains("kubeconfig") || lower.contains("passphrase") || lower.contains("certificate")
                || lower.contains("webhook") || lower.contains("cipher");
    }

    /**
     * 配置 Map 脱敏，敏感字段值替换为 ******
     *
     * @param config 配置
     * @return 脱敏后的配置
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> maskConfig(Map<String, Object> config) {
        if (config == null) {
            return null;
        }
        config.replaceAll((key, value) -> {
            if (isSensitiveKey(key) && value != null && !"".equals(value)) {
                return maskSecret();
            }
            if (value instanceof Map<?, ?> nested) {
                return maskConfig((Map<String, Object>) nested);
            }
            return value;
        });
        return config;
    }
}
