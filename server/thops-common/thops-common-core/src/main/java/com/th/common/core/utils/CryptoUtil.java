package com.th.common.core.utils;

import com.th.common.core.exception.UtilException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

/**
 * 加密工具类
 *
 * <p>提供三类能力：
 * <ul>
 *   <li>密码：BCrypt 加密与校验（自带随机盐，密文 60 位）</li>
 *   <li>对称加密：AES-GCM 加解密（用于令牌等短数据，随机 IV 自带完整性校验）</li>
 *   <li>摘要：SHA-256（用于版本快照的内容比对）、HMAC-SHA256（用于回调/Webhook 签名校验）</li>
 * </ul>
 */
public final class CryptoUtil {

    private static final String AES = "AES";
    private static final String AES_ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String SHA_256 = "SHA-256";
    private static final String HMAC_SHA_256 = "HmacSHA256";
    private static final String BCRYPT_PREFIX = "$2";
    private static final BCryptPasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

    private CryptoUtil() {
    }

    // ==================== 密码 ====================

    /**
     * BCrypt 哈希密码
     *
     * @param raw 明文密码
     * @return String BCrypt 哈希
     */
    public static String bcryptEncode(String raw) {
        if (StrUtil.isBlank(raw)) {
            throw new IllegalArgumentException("密码不能为空");
        }
        return PASSWORD_ENCODER.encode(raw);
    }

    /**
     * BCrypt 校验密码
     *
     * @param raw    明文密码
     * @param encoded 数据库中的哈希
     * @return boolean 是否匹配
     */
    public static boolean bcryptMatches(String raw, String encoded) {
        if (StrUtil.isBlank(raw) || StrUtil.isBlank(encoded)) {
            return false;
        }
        // 非 BCrypt 密文（历史 MD5/SHA1 数据）一律不通过，需重置密码
        if (!encoded.startsWith(BCRYPT_PREFIX)) {
            return false;
        }
        return PASSWORD_ENCODER.matches(raw, encoded);
    }

    // ==================== 摘要 ====================

    /**
     * 计算字符串的 SHA-256 摘要
     *
     * @param content 待计算内容，空字符串合法
     * @return 小写十六进制摘要，长度 64
     */
    public static String sha256Hex(String content) {
        if (content == null) {
            throw new IllegalArgumentException("待计算内容不能为空");
        }
        try {
            byte[] digest = MessageDigest.getInstance(SHA_256).digest(content.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new UtilException("SHA-256计算错误", e);
        }
    }

    // ==================== HMAC ====================

    /**
     * 计算 HMAC-SHA256 摘要，返回小写 hex
     *
     * @param content 待签名文本，按 UTF-8 编码后计算
     * @param secret  共享密钥
     * @return 小写十六进制摘要
     */
    public static String hmacSha256Hex(String content, String secret) {
        if (content == null) {
            throw new IllegalArgumentException("待签名内容不能为空");
        }
        return hmacSha256Hex(content.getBytes(StandardCharsets.UTF_8), secret);
    }

    /**
     * 计算 HMAC-SHA256 摘要，返回小写 hex
     *
     * <p>字节版本用于回调/Webhook 验签：必须对请求原始字节计算，转 String 再编码可能改变字节导致签名不匹配。
     *
     * @param content 待签名内容原始字节，签名方与校验方必须完全一致
     * @param secret  共享密钥
     * @return 小写十六进制摘要
     */
    public static String hmacSha256Hex(byte[] content, String secret) {
        if (content == null || StrUtil.isBlank(secret)) {
            throw new IllegalArgumentException("签名内容与密钥不能为空");
        }
        try {
            Mac mac = Mac.getInstance(HMAC_SHA_256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA_256));
            return HexFormat.of().formatHex(mac.doFinal(content));
        } catch (Exception e) {
            throw new UtilException("HMAC-SHA256计算错误", e);
        }
    }

    /**
     * 常量时间比较签名，避免时序侧信道
     *
     * @param expected 期望签名（hex）
     * @param actual   实际签名（hex）
     * @return 一致返回 true；忽略大小写以兼容 GitHub 等平台的大写签名头
     */
    public static boolean signatureEquals(String expected, String actual) {
        if (expected == null || actual == null) {
            return false;
        }
        return MessageDigest.isEqual(expected.toLowerCase().getBytes(StandardCharsets.UTF_8),
                actual.toLowerCase().getBytes(StandardCharsets.UTF_8));
    }

    // ==================== AES ====================

    /**
     * AES-GCM 加密，密文格式为 base64url(IV || 密文 || 认证标签)
     *
     * <p>每次加密生成随机 IV，相同明文产生不同密文；GCM 自带完整性校验，密文被篡改时解密直接失败。
     *
     * @param content 明文
     * @param key     密钥（长度必须为 16/24/32 字节）
     * @return String URL 安全的 Base64 密文
     */
    public static String aesEncrypt(String content, String key) {
        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            SECURE_RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(AES_ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), AES),
                    new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] cipherText = cipher.doFinal(content.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(cipherText, 0, combined, iv.length, cipherText.length);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(combined);
        } catch (Exception e) {
            throw new UtilException("AES加密错误", e);
        }
    }

    /**
     * AES-GCM 解密
     *
     * @param content URL 安全的 Base64 密文
     * @param key     密钥（长度必须为 16/24/32 字节）
     * @return String 明文
     */
    public static String aesDecrypt(String content, String key) {
        try {
            byte[] combined = Base64.getUrlDecoder().decode(content);
            if (combined.length <= GCM_IV_LENGTH) {
                throw new IllegalArgumentException("密文长度不合法");
            }
            byte[] iv = Arrays.copyOfRange(combined, 0, GCM_IV_LENGTH);
            byte[] cipherText = Arrays.copyOfRange(combined, GCM_IV_LENGTH, combined.length);
            Cipher cipher = Cipher.getInstance(AES_ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), AES),
                    new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            return new String(cipher.doFinal(cipherText), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new UtilException("AES解密错误", e);
        }
    }
}
