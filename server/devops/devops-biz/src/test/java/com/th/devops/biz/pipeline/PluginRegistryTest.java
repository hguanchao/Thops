package com.th.devops.biz.pipeline;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.JsonUtil;
import com.th.devops.api.dto.pipeline.StageDef;
import com.th.devops.api.dto.pipeline.TaskDef;
import com.th.devops.api.entity.Plugin;
import com.th.devops.api.entity.PluginGrant;
import com.th.devops.api.entity.PluginVersion;
import com.th.devops.api.enums.PluginStatusEnum;
import com.th.devops.api.enums.StageTypeEnum;
import com.th.devops.api.vo.PluginVO;
import com.th.devops.biz.mapper.PluginGrantMapper;
import com.th.devops.biz.mapper.PluginMapper;
import com.th.devops.biz.mapper.PluginVersionMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PluginRegistryTest {

    @Mock
    private PluginMapper pluginMapper;
    @Mock
    private PluginVersionMapper versionMapper;
    @Mock
    private PluginGrantMapper grantMapper;
    @InjectMocks
    private PluginRegistry registry;

    @BeforeAll
    static void initTableInfo() {
        new JsonUtil(JsonMapper.builder().build());
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Plugin.class);
        TableInfoHelper.initTableInfo(assistant, PluginGrant.class);
        TableInfoHelper.initTableInfo(assistant, PluginVersion.class);
    }

    @Test
    void withoutProjectReturnsOnlyBuiltinPlugins() {
        List<PluginVO> plugins = registry.list();
        assertTrue(plugins.stream().noneMatch(item -> "market-plugin".equals(item.getCode())));
    }

    @Test
    void withProjectIncludesGrantedMarketPlugin() {
        PluginGrant grant = new PluginGrant();
        grant.setPluginId(1L);
        grant.setProjectId(100L);
        when(grantMapper.selectList(any())).thenReturn(List.of(grant));
        when(pluginMapper.selectList(any())).thenReturn(List.of(plugin()));
        when(versionMapper.selectList(any())).thenReturn(List.of());

        List<PluginVO> plugins = registry.list(100L);

        assertTrue(plugins.stream().anyMatch(item -> "market-plugin".equals(item.getCode())));
    }

    @Test
    void rejectsUnauthorizedMarketPlugin() {
        when(pluginMapper.selectOne(any())).thenReturn(plugin());
        when(grantMapper.selectCount(any())).thenReturn(0L);

        assertThrows(ServiceException.class, () -> registry.validateStage(stage(), 999L));
    }

    @Test
    void acceptsAuthorizedMarketPluginWithValidParams() {
        PluginVersion version = new PluginVersion();
        version.setPluginId(1L);
        version.setVersion("1.0.0");
        version.setParamSchema("{\"type\":\"object\",\"required\":[\"script\"],\"properties\":{\"script\":{\"type\":\"string\"}}}");
        when(pluginMapper.selectOne(any())).thenReturn(plugin());
        when(grantMapper.selectCount(any())).thenReturn(1L);
        when(versionMapper.selectList(any())).thenReturn(List.of(version));

        assertDoesNotThrow(() -> registry.validateStage(stage(), 100L));
    }

    private Plugin plugin() {
        Plugin plugin = new Plugin();
        plugin.setId(1L);
        plugin.setCode("market-plugin");
        plugin.setName("市场插件");
        plugin.setScope("THIRD_PARTY");
        plugin.setStatus(PluginStatusEnum.ONLINE.getCode());
        plugin.setStageTypes("1,2,3,4,5,6");
        return plugin;
    }

    private StageDef stage() {
        StageDef stage = new StageDef();
        stage.setKey("build");
        stage.setName("构建");
        stage.setType(StageTypeEnum.BUILD.getCode());
        TaskDef task = new TaskDef();
        task.setKey("market-task");
        task.setPlugin("market-plugin");
        task.setWith(Map.of("script", "echo ok"));
        stage.setTasks(List.of(task));
        return stage;
    }
}
