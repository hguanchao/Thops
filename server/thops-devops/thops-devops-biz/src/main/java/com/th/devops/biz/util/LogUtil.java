package com.th.devops.biz.util;

import com.th.common.core.utils.StrUtil;

import java.nio.charset.StandardCharsets;

/**
 * 日志分段工具
 */
public final class LogUtil {

    private LogUtil() {
    }

    /**
     * 按字节截断日志，保留尾部
     *
     * @param content 日志
     * @param maxBytes 最大字节数
     * @return 截断后的日志
     */
    public static String truncate(String content, int maxBytes) {
        if (StrUtil.isBlank(content)) {
            return content;
        }
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        if (bytes.length <= maxBytes) {
            return content;
        }
        int start = bytes.length - maxBytes;
        // 从截断点向后找到第一个字符边界，避免把多字节字符切断
        while (start < bytes.length && (bytes[start] & 0xC0) == 0x80) {
            start++;
        }
        return "...[日志已截断]\n" + new String(bytes, start, bytes.length - start, StandardCharsets.UTF_8);
    }

    /**
     * 取日志尾部 N 行
     *
     * @param content 日志
     * @param lines   行数
     * @return 尾部日志
     */
    public static String tailLines(String content, int lines) {
        if (StrUtil.isBlank(content) || lines <= 0) {
            return content;
        }
        String[] split = content.split("\n");
        if (split.length <= lines) {
            return content;
        }
        StringBuilder builder = new StringBuilder();
        for (int i = split.length - lines; i < split.length; i++) {
            builder.append(split[i]).append('\n');
        }
        return builder.toString();
    }

    /**
     * 日志脱敏：把敏感变量值替换为 ******
     *
     * @param content  日志
     * @param secrets  敏感值列表
     * @return 脱敏后的日志
     */
    public static String redact(String content, Iterable<String> secrets) {
        if (StrUtil.isBlank(content) || secrets == null) {
            return content;
        }
        String result = content;
        for (String secret : secrets) {
            if (StrUtil.isNotBlank(secret) && secret.length() >= 4) {
                result = result.replace(secret, "******");
            }
        }
        return result;
    }
}
