package com.th.devops.biz.notify;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.th.system.api.feign.ISystemFeign;
import com.th.system.api.vo.UserImVO;
import com.th.devops.api.entity.AppMember;
import com.th.devops.api.entity.NotifyChannel;
import com.th.devops.biz.mapper.AppMemberMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotifyTargetResolverTest {

    @Mock
    private AppMemberMapper appMemberMapper;
    @Mock
    private ISystemFeign systemFeign;
    @InjectMocks
    private NotifyTargetResolver resolver;

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), AppMember.class);
    }

    @Test
    void manualModeReturnsConfiguredTarget() {
        NotifyChannel channel = channel(1, null, null);
        channel.setTargetUser("manual-user");
        assertEquals("manual-user", resolver.resolve(channel));
    }

    @Test
    void memberModeResolvesImUserIds() {
        NotifyChannel channel = channel(2, 1L, "OWNER,RELEASE");
        AppMember owner = new AppMember();
        owner.setUserId(10L);
        owner.setRole("OWNER");
        AppMember release = new AppMember();
        release.setUserId(20L);
        release.setRole("RELEASE");
        when(appMemberMapper.selectList(any())).thenReturn(List.of(owner, release));
        when(systemFeign.listImUsers(List.of(10L, 20L))).thenReturn(List.of(
                UserImVO.of(10L, "a", "A", "wecom-a"),
                UserImVO.of(20L, "b", "B", "wecom-b")));

        assertEquals("wecom-a|wecom-b", resolver.resolve(channel));
    }

    @Test
    void feignFailureFallsBackToConfiguredTarget() {
        NotifyChannel channel = channel(2, 1L, "OWNER");
        channel.setTargetUser("fallback");
        AppMember owner = new AppMember();
        owner.setUserId(10L);
        owner.setRole("OWNER");
        when(appMemberMapper.selectList(any())).thenReturn(List.of(owner));
        when(systemFeign.listImUsers(any())).thenThrow(new RuntimeException("system down"));

        assertEquals("fallback", resolver.resolve(channel));
    }

    private NotifyChannel channel(Integer targetMode, Long appId, String roles) {
        NotifyChannel channel = new NotifyChannel();
        channel.setType(1);
        channel.setSendMode(2);
        channel.setTargetMode(targetMode);
        channel.setAppId(appId);
        channel.setMemberRoles(roles);
        return channel;
    }
}
