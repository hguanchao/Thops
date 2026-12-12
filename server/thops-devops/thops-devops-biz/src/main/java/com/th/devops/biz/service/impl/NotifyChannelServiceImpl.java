package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.dto.NotifyChannelDTO;
import com.th.devops.api.entity.NotifyChannel;
import com.th.devops.api.enums.FlagEnum;
import com.th.devops.api.enums.NotifySendModeEnum;
import com.th.devops.api.enums.NotifyTargetModeEnum;
import com.th.devops.api.enums.NotifyTypeEnum;
import com.th.devops.api.vo.NotifyChannelVO;
import com.th.devops.biz.mapper.EnvMapper;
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
    private final EnvMapper envMapper;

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
        int sendMode = body.getSendMode() == null ? NotifySendModeEnum.ROBOT.getCode() : body.getSendMode();
        if (NotifySendModeEnum.of(sendMode) == null) {
            throw new ServiceException("通知发送方式不合法");
        }
        if (body.getEnvId() != null && envMapper.selectById(body.getEnvId()) == null) {
            throw new ServiceException("通知渠道绑定的环境不存在");
        }
        int targetMode = body.getTargetMode() == null ? NotifyTargetModeEnum.MANUAL.getCode() : body.getTargetMode();
        if (NotifyTargetModeEnum.of(targetMode) == null) {
            throw new ServiceException("接收人来源不合法");
        }
        if (NotifyTargetModeEnum.APP_MEMBER.getCode().equals(targetMode) && (body.getAppId() == null
                || body.getMemberRoles() == null || body.getMemberRoles().isEmpty())) {
            throw new ServiceException("按应用成员选人时应用和角色不能为空");
        }
        NotifyChannel channel = new NotifyChannel();
        channel.setId(body.getId());
        channel.setName(body.getName());
        channel.setType(body.getType());
        channel.setSendMode(sendMode);
        channel.setTargetUser(body.getTargetUser());
        channel.setTargetMode(targetMode);
        channel.setAppId(NotifyTargetModeEnum.APP_MEMBER.getCode().equals(targetMode) ? body.getAppId() : null);
        channel.setMemberRoles(NotifyTargetModeEnum.APP_MEMBER.getCode().equals(targetMode)
                ? String.join(",", body.getMemberRoles()) : null);
        channel.setEnvId(body.getEnvId());
        if (NotifySendModeEnum.ROBOT.getCode().equals(sendMode)) {
            if (StrUtil.isBlank(body.getWebhook()) && existing == null) {
                throw new ServiceException("webhook 不能为空");
            }
            channel.setWebhookCipher(StrUtil.isNotBlank(body.getWebhook())
                    ? cipherTemplate.encrypt(body.getWebhook().trim())
                    : existing.getWebhookCipher());
            channel.setSecretCipher(StrUtil.isNotBlank(body.getSecret())
                    ? cipherTemplate.encrypt(body.getSecret().trim())
                    : existing == null ? null : existing.getSecretCipher());
            channel.setConfigCipher(existing == null ? null : existing.getConfigCipher());
        } else {
            if (NotifyTargetModeEnum.MANUAL.getCode().equals(targetMode) && StrUtil.isBlank(body.getTargetUser())) {
                throw new ServiceException("应用消息接收人不能为空");
            }
            if ((body.getConfig() == null || body.getConfig().isEmpty()) && existing == null) {
                throw new ServiceException("应用消息参数不能为空");
            }
            channel.setWebhookCipher(null);
            channel.setSecretCipher(null);
            channel.setConfigCipher(body.getConfig() != null && !body.getConfig().isEmpty()
                    ? cipherTemplate.encrypt(JsonUtil.toJson(body.getConfig()))
                    : existing.getConfigCipher());
        }
        channel.setEvents(body.getEvents() == null || body.getEvents().isEmpty()
                ? "" : String.join(",", body.getEvents().stream().map(String::valueOf).toList()));
        channel.setEnabled(body.getEnabled() == null ? FlagEnum.YES.getCode() : body.getEnabled());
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
        vo.setSendMode(channel.getSendMode());
        try {
            vo.setWebhookMask(StrUtil.isBlank(channel.getWebhookCipher()) ? null
                    : MaskUtil.maskToken(cipherTemplate.decrypt(channel.getWebhookCipher())));
        } catch (Exception e) {
            vo.setWebhookMask("****");
        }
        vo.setSecretConfigured(StrUtil.isNotBlank(channel.getSecretCipher()));
        vo.setConfigConfigured(StrUtil.isNotBlank(channel.getConfigCipher()));
        vo.setTargetUser(channel.getTargetUser());
        vo.setTargetMode(channel.getTargetMode());
        vo.setAppId(channel.getAppId());
        vo.setMemberRoles(StrUtil.isBlank(channel.getMemberRoles()) ? List.of()
                : Arrays.stream(channel.getMemberRoles().split(",")).filter(StrUtil::isNotBlank).toList());
        vo.setEnvId(channel.getEnvId());
        if (channel.getEnvId() != null) {
            var env = envMapper.selectById(channel.getEnvId());
            vo.setEnvName(env == null ? null : env.getName());
        }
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
