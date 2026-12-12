package com.th.devops.biz.scheduling;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.StrUtil;
import com.th.devops.api.entity.NotifyChannel;
import com.th.devops.api.entity.Outbox;
import com.th.devops.api.enums.NotifyEventEnum;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.mapper.NotifyChannelMapper;
import com.th.devops.biz.mapper.OutboxMapper;
import com.th.devops.biz.notify.NotifyMessage;
import com.th.devops.biz.notify.NotifySender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;

/**
 * outbox 通知投递
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotifyDispatchJob {

    private final OutboxMapper outboxMapper;
    private final NotifyChannelMapper notifyChannelMapper;
    private final NotifySender notifySender;
    private final DevopsProperties properties;

    /**
     * 每 30 秒投递一次未发送事件
     */
    @Scheduled(fixedDelay = 30000)
    @SchedulerLock(name = "thopsNotifyDispatch", lockAtMostFor = "PT2M", lockAtLeastFor = "PT10S")
    public void dispatch() {
        Date now = new Date();
        List<Outbox> events = outboxMapper.selectList(Wrappers.<Outbox>lambdaQuery()
                .isNull(Outbox::getSentAt)
                .and(wrapper -> wrapper.isNull(Outbox::getNextRetryAt)
                        .or().le(Outbox::getNextRetryAt, now))
                .orderByAsc(Outbox::getId).last("limit 50"));
        if (CollUtil.isEmpty(events)) {
            return;
        }
        List<NotifyChannel> channels = notifyChannelMapper.selectList(
                Wrappers.<NotifyChannel>lambdaQuery().eq(NotifyChannel::getEnabled, 1));
        for (Outbox event : events) {
            process(event, channels);
        }
    }

    private void process(Outbox event, List<NotifyChannel> channels) {
        NotifyEventEnum eventEnum = NotifyEventEnum.ofName(event.getEventType());
        if (eventEnum == null) {
            event.setSentAt(new Date());
            event.setErrorMsg("未知事件类型");
            outboxMapper.updateById(event);
            return;
        }
        NotifyMessage message = parse(event.getPayload());
        if (message == null) {
            event.setSentAt(new Date());
            event.setErrorMsg("消息体解析失败");
            outboxMapper.updateById(event);
            return;
        }
        List<NotifyChannel> subscribed = channels.stream()
                .filter(channel -> com.th.devops.biz.notify.NotifyChannelMatcher.matches(
                        channel, eventEnum.getCode(), message.getEnvType()))
                .toList();
        if (subscribed.isEmpty()) {
            event.setSentAt(new Date());
            outboxMapper.updateById(event);
            return;
        }
        boolean allSuccess = true;
        for (NotifyChannel channel : subscribed) {
            if (notifySender.hasSuccess(channel.getId(), message.getEventId())) {
                continue;
            }
            if (!notifySender.send(channel, eventEnum, event.getPayload())) {
                allSuccess = false;
            }
        }
        event.setUpdateTime(new Date());
        if (allSuccess) {
            event.setSentAt(new Date());
            event.setErrorMsg(null);
        } else {
            int retry = event.getRetry() == null ? 0 : event.getRetry();
            retry++;
            event.setRetry(retry);
            event.setErrorMsg("存在渠道发送失败");
            if (retry > properties.getNotify().getMaxRetry()) {
                // 达到最大重试次数后停止投递，失败记录已保留在通知记录中
                event.setSentAt(new Date());
            } else {
                event.setNextRetryAt(new Date(System.currentTimeMillis() + backoffSeconds(retry) * 1000));
            }
        }
        outboxMapper.updateById(event);
    }

    private boolean subscribed(NotifyChannel channel, NotifyEventEnum event) {
        if (StrUtil.isBlank(channel.getEvents())) {
            return true;
        }
        return java.util.Arrays.stream(channel.getEvents().split(","))
                .map(String::trim)
                .anyMatch(item -> item.equals(String.valueOf(event.getCode())));
    }

    private NotifyMessage parse(String payload) {
        try {
            return JsonUtil.toBean(payload, NotifyMessage.class);
        } catch (Exception e) {
            return null;
        }
    }

    private long backoffSeconds(int retry) {
        String[] parts = properties.getNotify().getRetryBackoff().split(",");
        int index = Math.min(Math.max(retry - 1, 0), parts.length - 1);
        try {
            return Long.parseLong(parts[index].trim());
        } catch (NumberFormatException e) {
            return 60;
        }
    }
}
