package com.th.devops.biz.pipeline;

import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.JsonUtil;
import com.th.devops.api.dto.pipeline.StageDef;
import com.th.devops.api.dto.pipeline.TaskDef;
import com.th.devops.api.enums.StageTypeEnum;
import com.th.devops.api.vo.PluginVO;
import com.th.devops.biz.util.JsonSchemaValidator;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 内置插件注册表
 */
@Component
@SuppressWarnings("unchecked")
public class PluginRegistry {

    /**
     * 插件列表，不含参数 schema 的重复解析
     *
     * @return 插件
     */
    public List<PluginVO> list() {
        return Arrays.stream(BuiltinPluginEnum.values()).map(item -> {
            PluginVO vo = new PluginVO();
            vo.setCode(item.getCode());
            vo.setName(item.getName());
            vo.setStageTypes(item.getStageTypes().stream().map(StageTypeEnum::getCode).toList());
            vo.setSchema(JsonUtil.toBean(item.getSchema(), Map.class));
            vo.setDescription(item.getName());
            return vo;
        }).toList();
    }

    /**
     * 校验阶段内任务
     *
     * @param stage 阶段
     */
    public void validateStage(StageDef stage) {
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
            BuiltinPluginEnum plugin = BuiltinPluginEnum.of(task.getPlugin());
            if (plugin == null) {
                throw new ServiceException("任务[" + task.getKey() + "]插件[" + task.getPlugin() + "]不存在");
            }
            if (!plugin.getStageTypes().contains(stageType)) {
                throw new ServiceException("任务[" + task.getKey() + "]插件[" + plugin.getName()
                        + "]不适用于阶段类型[" + stageType.getDesc() + "]");
            }
            String error = JsonSchemaValidator.validate(task.getWith(), plugin.getSchema());
            if (error != null) {
                throw new ServiceException("任务[" + task.getKey() + "]参数不合法：" + error);
            }
            if (task.getTimeout() == null || task.getTimeout() <= 0) {
                task.setTimeout(600);
            }
        }
    }
}
