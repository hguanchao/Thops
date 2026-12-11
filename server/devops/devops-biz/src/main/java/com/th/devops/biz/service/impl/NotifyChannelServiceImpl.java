package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.dto.NotifyChannelDTO;
import com.th.devops.api.entity.NotifyChannel;
import com.th.devops.api.enums.NotifyTypeEnum;
import com.th.devops.api.vo.NotifyChannelVO;
import com.th.devops.biz.mapper.NotifyChannelMapper;
import com.th.devops.biz.service.INotifyChannelService;
import com.th.devops.biz.util.MaskUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * 通知渠道服务实现
 */
@Service
@RequiredArgsConstructor
public class NotifyChannelServiceImpl extends ServiceImpl<NotifyChannelMapper, NotifyChannel>
        implements INotifyChannelService {

    private final CipherTemplate cipherTemplate;

    @Override
    public List<NotifyChannelVO> pageList() {
        return list(Wrappers.<NotifyChannel>lambdaQuery().orderByDesc(NotifyChannel::getCreateTime))
                .stream().map(this::toVO).toList();
    }

    @Override
    public boolean save(NotifyChannelDTO body) {
        if (NotifyTypeEnum.of(body.getType()) == null) {
            throw new ServiceException("通知渠道类型不合法");
        }
        NotifyChannel existing = ObjUtil.isEmpty(body.getId()) ? null : getById(body.getId());
        if (ObjUtil.isNotEmpty(body.getId()) && existing == null) {
            throw new ServiceException("通知渠道不存在");
        }
        if (StrUtil.isBlank(body.getWebhook()) && existing == null) {
            throw new ServiceException("webhook 不能为空");
        }
        NotifyChannel channel = new NotifyChannel();
        channel.setId(body.getId());
        channel.setName(body.getName());
        channel.setType(body.getType());
        channel.setWebhookCipher(StrUtil.isNotBlank(body.getWebhook())
                ? cipherTemplate.encrypt(body.getWebhook().trim())
                : existing.getWebhookCipher());
        channel.setSecretCipher(StrUtil.isNotBlank(body.getSecret())
                ? cipherTemplate.encrypt(body.getSecret().trim())
                : existing == null ? null : existing.getSecretCipher());
        channel.setEvents(body.getEvents() == null || body.getEvents().isEmpty()
                ? null : String.join(",", body.getEvents().stream().map(String::valueOf).toList()));
        channel.setEnabled(body.getEnabled() == null ? 1 : body.getEnabled());
        channel.setRemark(body.getRemark());
        return existing == null ? save(channel) : updateById(channel);
    }

    @Override
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的渠道");
        }
        return removeByIds(ids);
    }

    @Override
    public List<NotifyChannel> listEnabled() {
        return list(Wrappers.<NotifyChannel>lambdaQuery().eq(NotifyChannel::getEnabled, 1));
    }

    private NotifyChannelVO toVO(NotifyChannel channel) {
        NotifyChannelVO vo = new NotifyChannelVO();
        vo.setId(channel.getId());
        vo.setName(channel.getName());
        vo.setType(channel.getType());
        try {
            vo.setWebhookMask(MaskUtil.maskToken(cipherTemplate.decrypt(channel.getWebhookCipher())));
        } catch (Exception e) {
            vo.setWebhookMask("****");
        }
        vo.setSecretConfigured(StrUtil.isNotBlank(channel.getSecretCipher()));
        vo.setEvents(StrUtil.isBlank(channel.getEvents()) ? List.of()
                : Arrays.stream(channel.getEvents().split(","))
                .filter(StrUtil::isNotBlank)
                .map(item -> Integer.valueOf(item.trim())).toList());
        vo.setEnabled(channel.getEnabled());
        vo.setRemark(channel.getRemark());
        vo.setCreateTime(channel.getCreateTime());
        return vo;
    }
}
