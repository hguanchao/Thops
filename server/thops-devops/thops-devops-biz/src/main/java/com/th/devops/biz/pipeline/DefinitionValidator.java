package com.th.devops.biz.pipeline;

import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.StrUtil;
import com.th.devops.api.dto.pipeline.PipelineDefinition;
import com.th.devops.api.dto.pipeline.StageDef;
import com.th.devops.api.enums.ExecutorTypeEnum;
import com.th.devops.api.enums.StageTypeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 编排 DSL 校验
 */
@Component
@RequiredArgsConstructor
public class DefinitionValidator {

    private static final Pattern KEY_PATTERN = Pattern.compile("^[a-zA-Z][a-zA-Z0-9_-]{0,63}$");

    private final PluginRegistry pluginRegistry;

    /**
     * 校验并补全默认值
     *
     * @param definition DSL
     */
    public void validate(PipelineDefinition definition) {
        validate(definition, null);
    }

    /**
     * 校验并补全默认值，带项目上下文用于市场插件授权校验
     */
    public void validate(PipelineDefinition definition, Long projectId) {
        if (definition == null || CollUtil.isEmpty(definition.getStages())) {
            throw new ServiceException("流水线至少需要一个阶段");
        }
        List<StageDef> stages = definition.getStages();
        Map<String, StageDef> stageMap = new HashMap<>();
        for (StageDef stage : stages) {
            if (StrUtil.isBlank(stage.getKey()) || !KEY_PATTERN.matcher(stage.getKey()).matches()) {
                throw new ServiceException("阶段标识不合法：" + stage.getKey());
            }
            if (stageMap.put(stage.getKey(), stage) != null) {
                throw new ServiceException("阶段标识重复：" + stage.getKey());
            }
            if (StrUtil.isBlank(stage.getName())) {
                throw new ServiceException("阶段[" + stage.getKey() + "]名称不能为空");
            }
            StageTypeEnum type = StageTypeEnum.of(stage.getType());
            if (type == null) {
                throw new ServiceException("阶段[" + stage.getName() + "]类型不合法");
            }
            ExecutorTypeEnum executor = ExecutorTypeEnum.of(stage.getExecutor());
            if (executor == null) {
                throw new ServiceException("阶段[" + stage.getName() + "]执行体不合法");
            }
            if (type.getFixedExecutor() != null && type.getFixedExecutor() != executor) {
                throw new ServiceException("阶段[" + stage.getName() + "]类型[" + type.getDesc()
                        + "]只能由 " + type.getFixedExecutor().getDesc() + " 执行");
            }
            if (stage.getDependsOn() == null) {
                stage.setDependsOn(new ArrayList<>());
            }
            if (stage.getContinueOnFail() == null) {
                stage.setContinueOnFail(false);
            }
            if ((type == StageTypeEnum.DEPLOY_NON_PROD || type == StageTypeEnum.PRODUCTION_RELEASE)
                    && stage.getEnvId() == null) {
                throw new ServiceException("阶段[" + stage.getName() + "]必须绑定环境");
            }
            pluginRegistry.validateStage(stage, projectId);
        }
        // 依赖引用与唯一开始节点
        List<StageDef> roots = new ArrayList<>();
        for (StageDef stage : stages) {
            for (String dependency : stage.getDependsOn()) {
                if (dependency.equals(stage.getKey())) {
                    throw new ServiceException("阶段[" + stage.getName() + "]不能依赖自身");
                }
                if (!stageMap.containsKey(dependency)) {
                    throw new ServiceException("阶段[" + stage.getName() + "]依赖的阶段[" + dependency + "]不存在");
                }
            }
            if (stage.getDependsOn().isEmpty()) {
                roots.add(stage);
            }
        }
        if (roots.isEmpty()) {
            throw new ServiceException("流水线缺少开始节点（无依赖的阶段）");
        }
        if (roots.size() > 1) {
            throw new ServiceException("流水线只能有一个开始节点，当前为："
                    + roots.stream().map(StageDef::getName).toList());
        }
        // 环检测 + 可达性：从唯一开始节点深搜，未到达的即孤立阶段
        Map<String, Integer> state = new HashMap<>();
        dfs(roots.get(0).getKey(), stages, stageMap, state);
        List<String> isolated = stages.stream().map(StageDef::getKey)
                .filter(key -> !state.containsKey(key)).toList();
        if (!isolated.isEmpty()) {
            throw new ServiceException("存在孤立阶段：" + isolated);
        }
    }

    /**
     * 深度优先遍历依赖图，state: 1=访问中 2=已完成
     *
     * @param key      当前阶段
     * @param stages   全部阶段
     * @param stageMap 阶段索引
     * @param state    遍历状态
     */
    private void dfs(String key, List<StageDef> stages, Map<String, StageDef> stageMap,
                     Map<String, Integer> state) {
        Integer current = state.get(key);
        if (current != null && current == 1) {
            throw new ServiceException("流水线阶段依赖存在环，节点[" + key + "]");
        }
        if (current != null && current == 2) {
            return;
        }
        state.put(key, 1);
        for (StageDef stage : stages) {
            if (stage.getDependsOn().contains(key)) {
                dfs(stage.getKey(), stages, stageMap, state);
            }
        }
        state.put(key, 2);
    }
}
