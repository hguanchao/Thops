package com.th.devops.biz.notify;

import com.th.common.core.utils.StrUtil;
import com.th.devops.api.entity.NotifyChannel;

/**
 * 通知渠道匹配：环境 + 事件订阅
 */
public final class NotifyChannelMatcher {

    private NotifyChannelMatcher() {
    }

    /**
     * 渠道是否应接收该事件
     *
     * @param channel   渠道
     * @param eventCode 事件编码
     * @param envId     事件环境id
     * @return 是否匹配
     */
    public static boolean matches(NotifyChannel channel, Integer eventCode, Long envId) {
        if (channel == null || (channel.getEnabled() != null && channel.getEnabled() != 1)) {
            return false;
        }
        if (channel.getEnvId() != null && !channel.getEnvId().equals(envId)) {
            return false;
        }
        if (StrUtil.isBlank(channel.getEvents())) {
            return true;
        }
        String code = String.valueOf(eventCode);
        return java.util.Arrays.stream(channel.getEvents().split(","))
                .map(String::trim)
                .anyMatch(code::equals);
    }
}
