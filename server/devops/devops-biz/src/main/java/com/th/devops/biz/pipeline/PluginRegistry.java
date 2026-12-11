package com.th.devops.biz.pipeline;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.StrUtil;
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
import com.th.devops.biz.util.JsonSchemaValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 插件注册表：内置插件 + 市场已授权插件
 */
@Component
@RequiredArgsConstructor
@SuppressWarnings("unchecked")
public class PluginRegistry {

    private final PluginMapper pluginMapper;
    private final PluginVersionMapper versionMapper;
    private final PluginGrantMapper grantMapper;

    /**
     * 全部可用插件（不含项目授权过滤），兼容旧调用
     */
    public List<PluginVO> list() {
        return list(null);
    }

    /**
     * 可用插件列表：内置插件始终可用，市场插件须上架且项目已授权
     *
     * @param projectId 项目id，为空时只返回内置插件
     */
    public List<PluginVO> list(Long projectId) {
        List<PluginVO> result = Arrays.stream(BuiltinPluginEnum.values()).map(item -> {
            PluginVO vo = new PluginVO();
            vo.setCode(item.getCode());
            vo.setName(item.getName());
            vo.setStageTypes(item.getStageTypes().stream().map(StageTypeEnum::getCode).toList());
            vo.setSchema(JsonUtil.toBean(item.getSchema(), Map.class));
            vo.setDescription(item.getName());
            return vo;
        }).collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
        result.addAll(marketPlugins(projectId));
        return result;
    }

    /**
     * 校验阶段内任务（不带项目上下文）
     */
    public void validateStage(StageDef stage) {
        validateStage(stage, null);
    }

    /**
     * 校验阶段内任务，市场插件须上架、授权且参数符合其版本 schema
     */
    public void validateStage(StageDef stage, Long projectId) {
        StageTypeEnum stageType = StageTypeEnum.of(stage.getType());
        if (stageType == null) {
            throw new ServiceException("阶段[" + stage.getKey() + "]类型不合法");
        }
        if (stage.getTasks() == null || stage.getTasks().isEmpty()) {
            // 准入与生产发布由平台状态机/发布单完成，不需要任务
            if (stageType == StageTypeEnum.ADMISSION || stageType == StageTypeEnum.PRODUCTION_RELEASE) {
                return;
            }
            throw new ServiceException("阶段[" + stage.getName() + "]至少需要一个任务");
        }
        for (TaskDef task : stage.getTasks()) {
            BuiltinPluginEnum builtin = BuiltinPluginEnum.of(task.getPlugin());
            if (builtin != null) {
                if (!builtin.getStageTypes().contains(stageType)) {
                    throw new ServiceException("任务[" + task.getKey() + "]插件[" + builtin.getName()
                            + "]不适用于阶段类型[" + stageType.getDesc() + "]");
                }
                validateParams(task, builtin.getSchema());
            } else {
                validateMarketPlugin(task, stageType, projectId);
            }
            if (task.getTimeout() == null || task.getTimeout() <= 0) {
                task.setTimeout(600);
            }
        }
    }

    private void validateMarketPlugin(TaskDef task, StageTypeEnum stageType, Long projectId) {
        Plugin plugin = pluginMapper.selectOne(Wrappers.<Plugin>lambdaQuery()
                .eq(Plugin::getCode, task.getPlugin())
                .eq(Plugin::getStatus, PluginStatusEnum.ONLINE.getCode()));
        if (plugin == null) {
            throw new ServiceException("任务[" + task.getKey() + "]插件[" + task.getPlugin() + "]不存在或已下架");
        }
        if (projectId != null && grantMapper.selectCount(Wrappers.<PluginGrant>lambdaQuery()
                .eq(PluginGrant::getPluginId, plugin.getId()).eq(PluginGrant::getProjectId, projectId)) == 0) {
            throw new ServiceException("任务[" + task.getKey() + "]插件[" + plugin.getName() + "]未授权给当前项目");
        }
        if (!parseStageTypes(plugin.getStageTypes()).contains(stageType.getCode())) {
            throw new ServiceException("任务[" + task.getKey() + "]插件[" + plugin.getName()
                    + "]不适用于阶段类型[" + stageType.getDesc() + "]");
        }
        List<PluginVersion> versions = versionMapper.selectList(Wrappers.<PluginVersion>lambdaQuery()
                .eq(PluginVersion::getPluginId, plugin.getId()).orderByDesc(PluginVersion::getCreateTime));
        String schema = versions.isEmpty() ? null : versions.get(0).getParamSchema();
        validateParams(task, schema);
    }

    private void validateParams(TaskDef task, String schema) {
        String error = JsonSchemaValidator.validate(task.getWith(), schema);
        if (error != null) {
            throw new ServiceException("任务[" + task.getKey() + "]参数不合法：" + error);
        }
    }

    private List<PluginVO> marketPlugins(Long projectId) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Plugin> wrapper =
                Wrappers.<Plugin>lambdaQuery().eq(Plugin::getStatus, PluginStatusEnum.ONLINE.getCode());
        if (projectId == null) {
            return List.of();
        }
        List<Long> grantedIds = grantMapper.selectList(Wrappers.<PluginGrant>lambdaQuery()
                .eq(PluginGrant::getProjectId, projectId)).stream().map(PluginGrant::getPluginId).distinct().toList();
        if (grantedIds.isEmpty()) {
            return List.of();
        }
        wrapper.in(Plugin::getId, grantedIds);
        List<Plugin> plugins = pluginMapper.selectList(wrapper);
        if (plugins.isEmpty()) {
            return List.of();
        }
        Map<Long, String> schemas = new HashMap<>();
        for (PluginVersion version : versionMapper.selectList(Wrappers.<PluginVersion>lambdaQuery()
                .in(PluginVersion::getPluginId, plugins.stream().map(Plugin::getId).toList())
                .orderByDesc(PluginVersion::getCreateTime))) {
            schemas.putIfAbsent(version.getPluginId(), version.getParamSchema());
        }
        return plugins.stream().map(plugin -> {
            PluginVO vo = new PluginVO();
            vo.setCode(plugin.getCode());
            vo.setName(plugin.getName());
            vo.setStageTypes(parseStageTypes(plugin.getStageTypes()));
            vo.setSchema(StrUtil.isBlank(schemas.get(plugin.getId()))
                    ? Map.of() : JsonUtil.toBean(schemas.get(plugin.getId()), Map.class));
            vo.setDescription(plugin.getDescription());
            return vo;
        }).toList();
    }

    private List<Integer> parseStageTypes(String value) {
        if (StrUtil.isBlank(value)) {
            return List.of();
        }
        return Arrays.stream(value.split(",")).map(String::trim).filter(StrUtil::isNotBlank)
                .map(item -> {
                    try {
                        return Integer.valueOf(item);
                    } catch (NumberFormatException e) {
                        return null;
                    }
                }).filter(Objects::nonNull).toList();
    }
}
