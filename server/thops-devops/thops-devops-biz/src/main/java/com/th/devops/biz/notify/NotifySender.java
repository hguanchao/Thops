package com.th.devops.biz.notify;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.entity.NotifyChannel;
import com.th.devops.api.entity.NotifyRecord;
import com.th.devops.api.enums.NotifyEventEnum;
import com.th.devops.api.enums.NotifySendModeEnum;
import com.th.devops.api.enums.NotifyStatusEnum;
import com.th.devops.api.enums.NotifyTypeEnum;
import com.th.devops.biz.mapper.NotifyRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 单渠道发送与记录
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotifySender {

    private final NotifyRecordMapper notifyRecordMapper;
    private final CipherTemplate cipherTemplate;
    private final WecomClient wecomClient;
    private final DingTalkClient dingTalkClient;
    private final NotifyTargetResolver targetResolver;

    /**
     * 发送一次并写记录
     *
     * @param channel 渠道
     * @param event   事件
     * @param payload 消息 JSON
     * @return 是否成功
     */
    public boolean send(NotifyChannel channel, NotifyEventEnum event, String payload) {
        NotifyMessage message = parse(payload);
        NotifyRecord record = findRetryRecord(channel.getId(), message.getEventId());
        if (record == null) {
            record = new NotifyRecord();
            record.setChannelId(channel.getId());
            record.setChannelType(channel.getType());
            record.setEvent(event.getCode());
            record.setPayload(payload);
            record.setStatus(NotifyStatusEnum.PENDING.getCode());
            record.setRetry(0);
            notifyRecordMapper.insert(record);
        }
        try {
            if (NotifyEventEnum.APPROVAL_PENDING.equals(event)) {
                sendApproval(channel, message);
            } else if (NotifySendModeEnum.APP.getCode().equals(channel.getSendMode())) {
                Map<String, String> config = appConfig(channel);
                String target = targetResolver.resolve(channel);
                if (NotifyTypeEnum.WECOM.getCode().equals(channel.getType())) {
                    wecomClient.sendAppMarkdown(config, target, message.getContent());
                } else {
                    dingTalkClient.sendWorkNoticeMarkdown(config, target,
                            message.getTitle(), message.getContent());
                }
            } else {
                String webhook = cipherTemplate.decrypt(channel.getWebhookCipher());
                String secret = cipherTemplate.decrypt(channel.getSecretCipher());
                if (StrUtil.isBlank(webhook)) {
                    throw new IllegalStateException("webhook 未配置");
                }
                if (NotifyTypeEnum.WECOM.getCode().equals(channel.getType())) {
                    wecomClient.sendMarkdown(webhook, secret, message.getContent());
                } else {
                    dingTalkClient.sendMarkdown(webhook, secret, message.getTitle(), message.getContent());
                }
            }
            record.setStatus(NotifyStatusEnum.SUCCESS.getCode());
            record.setSentAt(new Date());
            record.setErrorMsg(null);
            record.setRetry((record.getRetry() == null ? 0 : record.getRetry()) + 1);
            notifyRecordMapper.updateById(record);
            return true;
        } catch (Exception e) {
            record.setStatus(NotifyStatusEnum.FAILED.getCode());
            record.setRetry(record.getRetry() == null ? 1 : record.getRetry() + 1);
            record.setErrorMsg(truncate(e.getMessage()));
            notifyRecordMapper.updateById(record);
            log.warn("Notify send failed, channel={}, event={}", channel.getId(), event, e);
            return false;
        }
    }

    private void sendApproval(NotifyChannel channel, NotifyMessage message) {
        boolean appMode = NotifySendModeEnum.APP.getCode().equals(channel.getSendMode());
        String target = targetResolver.resolve(channel);
        if (NotifyTypeEnum.WECOM.getCode().equals(channel.getType())) {
            if (appMode) {
                wecomClient.sendAppApprovalCard(appConfig(channel), target, message.getTitle(),
                        message.getContent(), message.getWecomApproveUrl(), message.getWecomRejectUrl());
            } else {
                wecomClient.sendMarkdown(cipherTemplate.decrypt(channel.getWebhookCipher()),
                        cipherTemplate.decrypt(channel.getSecretCipher()), message.getContent());
            }
            return;
        }
        String text = StrUtil.isNotBlank(message.getDingText()) ? message.getDingText() : message.getContent();
        java.util.List<Map<String, String>> buttons = java.util.List.of(
                Map.of("title", "同意", "actionURL", message.getDingApproveUrl() == null ? "" : message.getDingApproveUrl()),
                Map.of("title", "拒绝", "actionURL", message.getDingRejectUrl() == null ? "" : message.getDingRejectUrl()));
        if (appMode) {
            dingTalkClient.sendWorkNoticeActionCard(appConfig(channel), target,
                    message.getTitle(), text, buttons);
        } else {
            dingTalkClient.sendActionCard(cipherTemplate.decrypt(channel.getWebhookCipher()),
                    cipherTemplate.decrypt(channel.getSecretCipher()), message.getTitle(), text, buttons);
        }
    }

    private Map<String, String> appConfig(NotifyChannel channel) {
        if (StrUtil.isBlank(channel.getConfigCipher())) {
            throw new IllegalStateException("应用消息参数未配置");
        }
        Map<String, Object> raw = JsonUtil.toBean(cipherTemplate.decrypt(channel.getConfigCipher()), Map.class);
        Map<String, String> config = new LinkedHashMap<>();
        if (raw != null) {
            raw.forEach((key, value) -> config.put(key, value == null ? null : String.valueOf(value)));
        }
        return config;
    }

    private NotifyRecord findRetryRecord(Long channelId, String eventId) {
        if (StrUtil.isBlank(eventId)) {
            return null;
        }
        return notifyRecordMapper.selectOne(Wrappers.<NotifyRecord>lambdaQuery()
                .eq(NotifyRecord::getChannelId, channelId)
                .ne(NotifyRecord::getStatus, NotifyStatusEnum.SUCCESS.getCode())
                .like(NotifyRecord::getPayload, eventId)
                .orderByDesc(NotifyRecord::getCreateTime)
                .last("limit 1"));
    }

    /**
     * 判断某渠道是否已成功发送同一事件
     *
     * @param channelId 渠道id
     * @param eventId   事件实例id
     * @return 是否成功
     */
    public boolean hasSuccess(Long channelId, String eventId) {
        if (StrUtil.isBlank(eventId)) {
            return false;
        }
        return notifyRecordMapper.selectCount(Wrappers.<NotifyRecord>lambdaQuery()
                .eq(NotifyRecord::getChannelId, channelId)
                .eq(NotifyRecord::getStatus, NotifyStatusEnum.SUCCESS.getCode())
                .like(NotifyRecord::getPayload, eventId)) > 0;
    }

    private NotifyMessage parse(String payload) {
        try {
            NotifyMessage message = JsonUtil.toBean(payload, NotifyMessage.class);
            if (message != null && message.getContent() != null) {
                return message;
            }
        } catch (Exception ignored) {
            // 兼容非 JSON 载荷
        }
        NotifyMessage message = new NotifyMessage();
        message.setTitle("Thops 通知");
        message.setContent(payload);
        return message;
    }

    private String truncate(String message) {
        if (message == null) {
            return null;
        }
        return message.length() > 1000 ? message.substring(0, 1000) : message;
    }
}
