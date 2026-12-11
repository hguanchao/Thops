package com.th.devops.biz.util;

import com.th.common.core.utils.CryptoUtil;
import com.th.common.core.utils.StrUtil;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.constant.DevopsConst;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 回调验签
 *
 * <p>HMAC-SHA256(secret, timestamp + "." + rawBody)，时间戳偏移超过 300s 拒绝。
 */
@Component
@RequiredArgsConstructor
public class CallbackVerifier {

    private final DevopsProperties properties;

    /**
     * 校验回调签名
     *
     * @param timestamp 时间戳头，秒
     * @param signature 签名头，hex
     * @param rawBody   原始报文
     */
    public void verify(String timestamp, String signature, String rawBody) {
        if (StrUtil.isBlank(timestamp) || StrUtil.isBlank(signature)) {
            throw new com.th.common.core.exception.ServiceException(
                    com.th.common.core.http.HttpStatus.UN_AUTHORIZED, "缺失回调签名");
        }
        long ts;
        try {
            ts = Long.parseLong(timestamp.trim());
        } catch (NumberFormatException e) {
            throw new com.th.common.core.exception.ServiceException(
                    com.th.common.core.http.HttpStatus.UN_AUTHORIZED, "回调时间戳格式错误");
        }
        long offset = Math.abs(System.currentTimeMillis() / 1000 - ts);
        if (offset > DevopsConst.CALLBACK_TS_WINDOW_SECONDS) {
            throw new com.th.common.core.exception.ServiceException(
                    com.th.common.core.http.HttpStatus.UN_AUTHORIZED, "回调时间戳已过期");
        }
        String expected = CryptoUtil.hmacSha256Hex(timestamp.trim() + "." + rawBody, properties.getCallbackSecret());
        if (!CryptoUtil.signatureEquals(expected, signature.trim())) {
            throw new com.th.common.core.exception.ServiceException(
                    com.th.common.core.http.HttpStatus.UN_AUTHORIZED, "回调签名校验失败");
        }
    }
}
