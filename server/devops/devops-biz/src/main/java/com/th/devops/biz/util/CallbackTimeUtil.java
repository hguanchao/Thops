package com.th.devops.biz.util;

import com.th.common.core.utils.StrUtil;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date;

/**
 * 回调时间解析，兼容毫秒时间戳、ISO-8601 与常见格式
 */
public final class CallbackTimeUtil {

    private static final DateTimeFormatter[] FORMATTERS = {
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS")
    };

    private CallbackTimeUtil() {
    }

    /**
     * 解析时间文本
     *
     * @param text 时间文本
     * @return Date，无法解析返回 null
     */
    public static Date parse(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        String value = text.trim();
        if (value.chars().allMatch(Character::isDigit)) {
            long epoch = Long.parseLong(value);
            // 10 位按秒、13 位按毫秒
            return new Date(value.length() <= 10 ? epoch * 1000 : epoch);
        }
        try {
            return Date.from(Instant.parse(value));
        } catch (DateTimeParseException ignored) {
            // 继续尝试其他格式
        }
        try {
            return Date.from(OffsetDateTime.parse(value).toInstant());
        } catch (DateTimeParseException ignored) {
            // 继续尝试其他格式
        }
        for (DateTimeFormatter formatter : FORMATTERS) {
            try {
                LocalDateTime localDateTime = LocalDateTime.parse(value, formatter);
                return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
            } catch (DateTimeParseException ignored) {
                // 继续尝试下一个格式
            }
        }
        try {
            LocalDate localDate = LocalDate.parse(value);
            return Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }
}
