package com.th.common.security.utils;

import com.th.common.core.utils.CryptoUtil;
import com.th.common.security.config.props.SecurityProperties;

/**
 * 凭据加密模板
 *
 * <p>统一使用 {@code thops.security.secret-key} 做 AES-GCM 加解密，Token、webhook 密钥、
 * kubeconfig、敏感变量等需要落库的凭据都走这里，避免各处自行选择算法或密钥。
 */
public class CipherTemplate {

    private final SecurityProperties properties;

    /**
     * 构造器注入安全配置
     *
     * @param properties 安全配置
     */
    public CipherTemplate(SecurityProperties properties) {
        this.properties = properties;
    }

    /**
     * 加密
     *
     * @param plain 明文，为空时返回 null
     * @return 密文
     */
    public String encrypt(String plain) {
        if (plain == null || plain.isEmpty()) {
            return null;
        }
        return CryptoUtil.aesEncrypt(plain, properties.getSecretKey());
    }

    /**
     * 解密
     *
     * @param cipher 密文，为空时返回 null
     * @return 明文
     */
    public String decrypt(String cipher) {
        if (cipher == null || cipher.isEmpty()) {
            return null;
        }
        return CryptoUtil.aesDecrypt(cipher, properties.getSecretKey());
    }

    /**
     * 按密钥做 HMAC-SHA256 签名
     *
     * @param content 内容
     * @param key     密钥
     * @return 小写 hex 签名
     */
    public String hmacSha256(String content, String key) {
        return CryptoUtil.hmacSha256Hex(content, key);
    }
}
