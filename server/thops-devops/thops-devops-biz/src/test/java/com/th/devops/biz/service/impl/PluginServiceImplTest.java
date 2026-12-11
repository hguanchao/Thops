package com.th.devops.biz.service.impl;

import com.th.common.core.exception.ServiceException;
import com.th.devops.api.dto.PluginGrantDTO;
import com.th.devops.api.dto.PluginVersionDTO;
import com.th.devops.api.entity.Plugin;
import com.th.devops.api.enums.PluginStatusEnum;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.PluginGrantMapper;
import com.th.devops.biz.mapper.PluginMapper;
import com.th.devops.biz.mapper.PluginVersionMapper;
import com.th.devops.biz.mapper.ProjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PluginServiceImplTest {

    @Mock
    private PluginMapper pluginMapper;
    @Mock
    private PluginVersionMapper versionMapper;
    @Mock
    private PluginGrantMapper grantMapper;
    @Mock
    private ProjectMapper projectMapper;
    @Mock
    private AuditService auditService;
    @InjectMocks
    private PluginServiceImpl service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "baseMapper", pluginMapper);
    }

    @Test
    void duplicateVersionRejected() {
        when(pluginMapper.selectById(1L)).thenReturn(plugin());
        when(versionMapper.selectCount(any())).thenReturn(1L);
        PluginVersionDTO body = new PluginVersionDTO();
        body.setPluginId(1L);
        body.setVersion("1.0.0");

        assertThrows(ServiceException.class, () -> service.addVersion(body));
    }

    @Test
    void offlineSetsStatus() {
        when(pluginMapper.selectById(1L)).thenReturn(plugin());
        when(pluginMapper.updateById(any(Plugin.class))).thenReturn(1);

        assertDoesNotThrow(() -> service.offline(1L));
    }

    @Test
    void rateOutOfRangeRejected() {
        assertThrows(ServiceException.class, () -> service.rate(1L, BigDecimal.valueOf(6)));
    }

    @Test
    void duplicateGrantRejected() {
        when(pluginMapper.selectById(1L)).thenReturn(plugin());
        when(projectMapper.selectById(2L)).thenReturn(new com.th.devops.api.entity.Project());
        when(grantMapper.selectCount(any())).thenReturn(1L);
        PluginGrantDTO body = new PluginGrantDTO();
        body.setPluginId(1L);
        body.setProjectId(2L);

        assertThrows(ServiceException.class, () -> service.grant(body));
    }

    private Plugin plugin() {
        Plugin plugin = new Plugin();
        plugin.setId(1L);
        plugin.setCode("market-plugin");
        plugin.setName("市场插件");
        plugin.setStatus(PluginStatusEnum.ONLINE.getCode());
        return plugin;
    }
}
