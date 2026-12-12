package com.th.devops.biz.notify;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.StrUtil;
import com.th.devops.api.entity.AppMember;
import com.th.devops.api.entity.NotifyChannel;
import com.th.devops.api.enums.NotifyTargetModeEnum;
import com.th.devops.api.enums.NotifyTypeEnum;
import com.th.devops.biz.mapper.AppMemberMapper;
import com.th.system.api.feign.ISystemFeign;
import com.th.system.api.vo.UserImVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * 通知接收人解析：手动填写或按应用成员角色解析 IM userid
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotifyTargetResolver {

    private final AppMemberMapper appMemberMapper;
    private final ISystemFeign systemFeign;

    /**
     * 解析渠道接收人
     *
     * @param channel 渠道
     * @return 接收人字符串，企微 | 分隔、钉钉逗号分隔
     */
    public String resolve(NotifyChannel channel) {
        if (channel == null) {
            return null;
        }
        if (!NotifyTargetModeEnum.APP_MEMBER.getCode().equals(channel.getTargetMode())
                || channel.getAppId() == null || StrUtil.isBlank(channel.getMemberRoles())) {
            return channel.getTargetUser();
        }
        List<String> roles = Arrays.stream(channel.getMemberRoles().split(","))
                .map(String::trim).filter(StrUtil::isNotBlank).toList();
        List<AppMember> members = appMemberMapper.selectList(Wrappers.<AppMember>lambdaQuery()
                .eq(AppMember::getAppId, channel.getAppId())
                .in(AppMember::getRole, roles));
        if (CollUtil.isEmpty(members)) {
            log.warn("No app members for notify channel, channelId={}, appId={}, roles={}",
                    channel.getId(), channel.getAppId(), roles);
            return channel.getTargetUser();
        }
        List<Long> userIds = members.stream().map(AppMember::getUserId).distinct().toList();
        List<UserImVO> users;
        try {
            users = systemFeign.listImUsers(userIds);
        } catch (Exception e) {
            log.warn("Resolve app member IM users failed, channelId={}, appId={}", channel.getId(), channel.getAppId(), e);
            return channel.getTargetUser();
        }
        List<String> imUserIds = users == null ? List.of() : users.stream()
                .map(UserImVO::getImUserId).filter(StrUtil::isNotBlank).distinct().toList();
        return imUserIds.isEmpty() ? channel.getTargetUser()
                : String.join(NotifyTypeEnum.WECOM.getCode().equals(channel.getType()) ? "|" : ",", imUserIds);
    }
}
