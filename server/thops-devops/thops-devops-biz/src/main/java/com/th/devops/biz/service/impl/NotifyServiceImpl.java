package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.jdbc.provider.Page;
import com.th.devops.api.dto.query.NotifyQuery;
import com.th.devops.api.entity.Approval;
import com.th.devops.api.entity.NotifyChannel;
import com.th.devops.api.entity.NotifyRecord;
import com.th.devops.api.entity.Outbox;
import com.th.devops.api.enums.NotifyEventEnum;
import com.th.devops.api.vo.NotifyRecordVO;
import com.th.devops.biz.mapper.NotifyChannelMapper;
import com.th.devops.biz.mapper.NotifyRecordMapper;
import com.th.devops.biz.mapper.OutboxMapper;
import com.th.devops.biz.notify.NotifyMessage;
import com.th.devops.biz.notify.NotifySender;
import com.th.devops.biz.notify.NotifyTemplate;
import com.th.devops.biz.service.INotifyService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

/**
 * 通知服务实现
 */
@Service
@RequiredArgsConstructor
public class NotifyServiceImpl implements INotifyService {

    private final OutboxMapper outboxMapper;
    private final NotifyRecordMapper notifyRecordMapper;
    private final NotifyChannelMapper notifyChannelMapper;
    private final NotifySender notifySender;

    @Override
    public void dispatch(NotifyEventEnum event, Map<String, Object> context) {
        NotifyMessage message = new NotifyMessage();
        message.setEventId(UUID.randomUUID().toString());
        message.setTitle(NotifyTemplate.title(event));
        message.setContent(NotifyTemplate.render(event, context));
        Object envType = context.get("envType");
        if (envType instanceof Number number) {
            message.setEnvType(number.intValue());
        } else if (envType != null) {
            try {
                message.setEnvType(Integer.valueOf(String.valueOf(envType)));
            } catch (NumberFormatException ignored) {
                // 非数字环境类型按不限处理
            }
        }
        Outbox outbox = new Outbox();
        outbox.setEventType(event.name());
        outbox.setPayload(JsonUtil.toJson(message));
        outbox.setRetry(0);
        outboxMapper.insert(outbox);
    }

    @Override
    public void dispatchApproval(Approval approval, Integer envType, String wecomContent, String dingText,
                                 String wecomApproveUrl, String wecomRejectUrl,
                                 String dingApproveUrl, String dingRejectUrl) {
        NotifyMessage message = new NotifyMessage();
        message.setEventId(UUID.randomUUID().toString());
        message.setTitle("Thops 审批待处理");
        message.setContent(wecomContent);
        message.setDingText(dingText);
        message.setEnvType(envType);
        message.setWecomApproveUrl(wecomApproveUrl);
        message.setWecomRejectUrl(wecomRejectUrl);
        message.setDingApproveUrl(dingApproveUrl);
        message.setDingRejectUrl(dingRejectUrl);
        Outbox outbox = new Outbox();
        outbox.setEventType(NotifyEventEnum.APPROVAL_PENDING.name());
        outbox.setPayload(JsonUtil.toJson(message));
        outbox.setRetry(0);
        outboxMapper.insert(outbox);
    }

    @Override
    public IPage<NotifyRecordVO> pageList(NotifyQuery body) {
        IPage<NotifyRecord> page = notifyRecordMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(body.getCurrent(), body.getSize()),
                Wrappers.<NotifyRecord>lambdaQuery()
                        .eq(ObjUtil.isNotEmpty(body.getChannelId()), NotifyRecord::getChannelId, body.getChannelId())
                        .eq(ObjUtil.isNotEmpty(body.getChannelType()), NotifyRecord::getChannelType, body.getChannelType())
                        .eq(ObjUtil.isNotEmpty(body.getEvent()), NotifyRecord::getEvent, body.getEvent())
                        .eq(ObjUtil.isNotEmpty(body.getStatus()), NotifyRecord::getStatus, body.getStatus())
                        .orderByDesc(NotifyRecord::getCreateTime));
        IPage<NotifyRecordVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(BeanUtil.copy(page.getRecords(), NotifyRecordVO.class));
        return result;
    }

    @Override
    public boolean resend(Long id) {
        NotifyRecord record = notifyRecordMapper.selectById(id);
        if (record == null) {
            throw new ServiceException("通知记录不存在");
        }
        NotifyChannel channel = notifyChannelMapper.selectById(record.getChannelId());
        if (channel == null) {
            throw new ServiceException("通知渠道已删除");
        }
        NotifyEventEnum event = NotifyEventEnum.of(record.getEvent());
        if (event == null) {
            throw new ServiceException("通知事件不合法");
        }
        return notifySender.send(channel, event, record.getPayload());
    }
}
