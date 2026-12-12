package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.jdbc.provider.Page;
import com.th.devops.api.dto.PipelineDTO;
import com.th.devops.api.dto.pipeline.PipelineDefinition;
import com.th.devops.api.dto.pipeline.StageDef;
import com.th.devops.api.dto.pipeline.TaskDef;
import com.th.devops.api.dto.pipeline.TriggerRule;
import com.th.devops.api.dto.query.PipelineQuery;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.Pipeline;
import com.th.devops.api.entity.PipelineVersion;
import com.th.devops.api.enums.AppStatusEnum;
import com.th.devops.api.enums.EnvTypeEnum;
import com.th.devops.api.enums.FlagEnum;
import com.th.devops.api.enums.StageTypeEnum;
import com.th.devops.api.vo.PipelineDetailVO;
import com.th.devops.api.vo.PipelineVO;
import com.th.devops.api.vo.PipelineVersionVO;
import com.th.devops.api.vo.PluginVO;
import com.th.devops.api.vo.VersionCompareVO;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.PipelineMapper;
import com.th.devops.biz.mapper.PipelineVersionMapper;
import com.th.devops.biz.pipeline.DefinitionValidator;
import com.th.devops.biz.pipeline.PipelineSavedEvent;
import com.th.devops.biz.pipeline.PluginRegistry;
import com.th.devops.biz.service.IPipelineService;
import com.th.devops.biz.service.IPluginService;
import com.th.devops.biz.util.TextDiffUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 流水线服务实现
 */
@Service
@RequiredArgsConstructor
public class PipelineServiceImpl extends ServiceImpl<PipelineMapper, Pipeline> implements IPipelineService {

    private static final Pattern CODE_PATTERN = Pattern.compile("^[a-z][a-z0-9-]{1,63}$");

    private final PipelineVersionMapper pipelineVersionMapper;
    private final AppMapper appMapper;
    private final AppEnvMapper appEnvMapper;
    private final DefinitionValidator definitionValidator;
    private final PluginRegistry pluginRegistry;
    private final IPluginService pluginService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public IPage<PipelineVO> pageList(PipelineQuery body) {
        LambdaQueryWrapper<Pipeline> wrapper = Wrappers.<Pipeline>lambdaQuery()
                .eq(ObjUtil.isNotEmpty(body.getAppId()), Pipeline::getAppId, body.getAppId())
                .like(StrUtil.isNotBlank(body.getCode()), Pipeline::getCode, body.getCode())
                .like(StrUtil.isNotBlank(body.getName()), Pipeline::getName, body.getName())
                .eq(ObjUtil.isNotEmpty(body.getStatus()), Pipeline::getStatus, body.getStatus())
                .orderByDesc(Pipeline::getCreateTime);
        IPage<Pipeline> page = page(Page.create(body), wrapper);
        IPage<PipelineVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        if (CollUtil.isEmpty(page.getRecords())) {
            result.setRecords(List.of());
            return result;
        }
        Map<Long, App> apps = appMapper.selectBatchIds(
                        page.getRecords().stream().map(Pipeline::getAppId).distinct().toList())
                .stream().collect(Collectors.toMap(App::getId, Function.identity()));
        result.setRecords(page.getRecords().stream().map(pipeline -> {
            PipelineVO vo = BeanUtil.copy(pipeline, PipelineVO.class);
            App app = apps.get(pipeline.getAppId());
            if (app != null) {
                vo.setAppCode(app.getCode());
                vo.setAppName(app.getName());
                vo.setMain(pipeline.getId().equals(app.getMainPipelineId()));
            }
            return vo;
        }).toList());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(PipelineDTO body) {
        if (!CODE_PATTERN.matcher(body.getCode()).matches()) {
            throw new ServiceException("流水线编码须以小写字母开头，仅含小写字母、数字与中划线");
        }
        App app = appMapper.selectById(body.getAppId());
        if (app == null) {
            throw new ServiceException("应用不存在");
        }
        if (AppStatusEnum.ARCHIVED.getCode().equals(app.getStatus())) {
            throw new ServiceException("应用已归档，不能保存流水线");
        }
        validateDefinition(body.getDefinition(), app.getProjectId(), app.getId());
        long count = count(Wrappers.<Pipeline>lambdaQuery().eq(Pipeline::getAppId, body.getAppId())
                .eq(Pipeline::getCode, body.getCode())
                .ne(ObjUtil.isNotEmpty(body.getId()), Pipeline::getId, body.getId()));
        if (count > 0) {
            throw new ServiceException("同一应用下流水线编码[" + body.getCode() + "]已存在");
        }
        Pipeline existing = ObjUtil.isEmpty(body.getId()) ? null : getById(body.getId());
        if (ObjUtil.isNotEmpty(body.getId()) && existing == null) {
            throw new ServiceException("流水线不存在");
        }
        if (existing != null && !existing.getAppId().equals(body.getAppId())) {
            throw new ServiceException("流水线所属应用不可修改");
        }
        Pipeline pipeline = BeanUtil.copy(body, Pipeline.class);
        pipeline.setTriggerConfig(serializeTriggers(body.getTriggers()));
        pipeline.setStatus(body.getStatus() == null ? 1 : body.getStatus());
        if (existing == null) {
            pipeline.setCurrentVersion(0);
            save(pipeline);
        } else {
            pipeline.setCurrentVersion(existing.getCurrentVersion());
            updateById(pipeline);
        }
        int version = (pipeline.getCurrentVersion() == null ? 0 : pipeline.getCurrentVersion()) + 1;
        PipelineVersion versionEntity = new PipelineVersion();
        versionEntity.setPipelineId(pipeline.getId());
        versionEntity.setVersion(version);
        versionEntity.setDefinition(JsonUtil.toJson(body.getDefinition()));
        versionEntity.setLocked(0);
        versionEntity.setRemark(body.getRemark());
        pipelineVersionMapper.insert(versionEntity);
        recordPluginUsage(body.getDefinition(), app.getProjectId());
        lambdaUpdate().eq(Pipeline::getId, pipeline.getId())
                .set(Pipeline::getCurrentVersion, version).update();
        if (app.getMainPipelineId() == null) {
            app.setMainPipelineId(pipeline.getId());
            appMapper.updateById(app);
        }
        eventPublisher.publishEvent(new PipelineSavedEvent(pipeline.getId(), pipeline.getAppId()));
        return true;
    }

    @Override
    public PipelineDetailVO detail(Long id) {
        Pipeline pipeline = requirePipeline(id);
        PipelineVersion version = getVersion(id, pipeline.getCurrentVersion());
        return toDetail(pipeline, version);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的流水线");
        }
        boolean isSuccess = removeByIds(ids);
        if (isSuccess) {
            pipelineVersionMapper.delete(Wrappers.<PipelineVersion>lambdaQuery()
                    .in(PipelineVersion::getPipelineId, ids));
            List<App> apps = appMapper.selectList(Wrappers.<App>lambdaQuery().in(App::getMainPipelineId, ids));
            for (App app : apps) {
                app.setMainPipelineId(null);
                appMapper.updateById(app);
            }
        }
        return isSuccess;
    }

    @Override
    public PipelineDefinition preview(PipelineDTO body) {
        App app = body.getAppId() == null ? null : appMapper.selectById(body.getAppId());
        validateDefinition(body.getDefinition(), app == null ? null : app.getProjectId(),
                app == null ? null : app.getId());
        return body.getDefinition();
    }

    @Override
    public List<PipelineVersionVO> versionList(Long pipelineId) {
        requirePipeline(pipelineId);
        return pipelineVersionMapper.selectList(Wrappers.<PipelineVersion>lambdaQuery()
                        .eq(PipelineVersion::getPipelineId, pipelineId)
                        .orderByDesc(PipelineVersion::getVersion))
                .stream().map(item -> BeanUtil.copy(item, PipelineVersionVO.class)).toList();
    }

    @Override
    public PipelineDetailVO versionDetail(Long pipelineId, Integer version) {
        Pipeline pipeline = requirePipeline(pipelineId);
        PipelineVersion versionEntity = getVersion(pipelineId, version);
        return toDetail(pipeline, versionEntity);
    }

    @Override
    public VersionCompareVO versionCompare(Long pipelineId, Integer left, Integer right) {
        PipelineVersion leftVersion = getVersion(pipelineId, left);
        PipelineVersion rightVersion = getVersion(pipelineId, right);
        VersionCompareVO vo = new VersionCompareVO();
        vo.setLeft(BeanUtil.copy(leftVersion, PipelineVersionVO.class));
        vo.setRight(BeanUtil.copy(rightVersion, PipelineVersionVO.class));
        vo.setDiff(TextDiffUtil.diff(pretty(leftVersion.getDefinition()), pretty(rightVersion.getDefinition())));
        return vo;
    }

    @Override
    public Integer rollbackToVersion(Long pipelineId, Integer version) {
        Pipeline pipeline = requirePipeline(pipelineId);
        PipelineVersion source = getVersion(pipelineId, version);
        int next = (pipeline.getCurrentVersion() == null ? 0 : pipeline.getCurrentVersion()) + 1;
        PipelineVersion target = new PipelineVersion();
        target.setPipelineId(pipelineId);
        target.setVersion(next);
        target.setDefinition(source.getDefinition());
        target.setLocked(0);
        target.setRemark("回滚自 v" + version);
        pipelineVersionMapper.insert(target);
        lambdaUpdate().eq(Pipeline::getId, pipelineId).set(Pipeline::getCurrentVersion, next).update();
        eventPublisher.publishEvent(new PipelineSavedEvent(pipelineId, pipeline.getAppId()));
        return next;
    }

    @Override
    public boolean lock(Long pipelineId, Integer version, Integer locked) {
        PipelineVersion versionEntity = getVersion(pipelineId, version);
        versionEntity.setLocked(locked == null || FlagEnum.YES.getCode().equals(locked) ? 1 : 0);
        return pipelineVersionMapper.updateById(versionEntity) > 0;
    }

    @Override
    public List<PluginVO> plugins(Long pipelineId) {
        Long projectId = null;
        if (pipelineId != null) {
            Pipeline pipeline = getById(pipelineId);
            if (pipeline != null) {
                App app = appMapper.selectById(pipeline.getAppId());
                if (app != null) {
                    projectId = app.getProjectId();
                }
            }
        }
        return pluginRegistry.list(projectId);
    }

    @Override
    public PipelineVersionDefinition getDefinition(Long pipelineId, Integer version) {
        Pipeline pipeline = requirePipeline(pipelineId);
        PipelineVersion versionEntity = getVersion(pipelineId, version == null ? pipeline.getCurrentVersion() : version);
        PipelineDefinition definition = parseDefinition(versionEntity.getDefinition());
        return new PipelineVersionDefinition(versionEntity.getVersion(), definition,
                FlagEnum.YES.getCode().equals(versionEntity.getLocked()));
    }

    /**
     * 流水线保存时累计市场插件使用量
     */
    private void recordPluginUsage(PipelineDefinition definition, Long projectId) {
        if (definition == null || definition.getStages() == null) {
            return;
        }
        definition.getStages().stream()
                .filter(stage -> stage.getTasks() != null)
                .flatMap(stage -> stage.getTasks().stream())
                .map(TaskDef::getPlugin)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .forEach(plugin -> pluginService.recordUsage(plugin, projectId));
    }

    private void validateDefinition(PipelineDefinition definition, Long projectId, Long appId) {
        definitionValidator.validate(definition, projectId);
        for (StageDef stage : definition.getStages()) {
            StageTypeEnum stageType = StageTypeEnum.of(stage.getType());
            if (stageType == StageTypeEnum.DEPLOY_NON_PROD || stageType == StageTypeEnum.PRODUCTION_RELEASE) {
                AppEnv env = appEnvMapper.selectById(stage.getEnvId());
                if (env == null) {
                    throw new ServiceException("阶段[" + stage.getName() + "]绑定的环境不存在");
                }
                if (appId != null && !appId.equals(env.getAppId())) {
                    throw new ServiceException("阶段[" + stage.getName() + "]绑定的环境不属于该应用");
                }
                if (stageType == StageTypeEnum.DEPLOY_NON_PROD
                        && EnvTypeEnum.PROD.getCode().equals(env.getType())) {
                    throw new ServiceException("部署非生产阶段[" + stage.getName() + "]不能绑定生产环境");
                }
                if (stageType == StageTypeEnum.PRODUCTION_RELEASE
                        && !EnvTypeEnum.PROD.getCode().equals(env.getType())) {
                    throw new ServiceException("生产发布阶段[" + stage.getName() + "]必须绑定生产环境");
                }
            }
        }
    }

    private Pipeline requirePipeline(Long id) {
        Pipeline pipeline = getById(id);
        if (pipeline == null) {
            throw new ServiceException("流水线不存在");
        }
        return pipeline;
    }

    private PipelineVersion getVersion(Long pipelineId, Integer version) {
        PipelineVersion versionEntity = pipelineVersionMapper.selectOne(Wrappers.<PipelineVersion>lambdaQuery()
                .eq(PipelineVersion::getPipelineId, pipelineId)
                .eq(PipelineVersion::getVersion, version));
        if (versionEntity == null) {
            throw new ServiceException("流水线版本不存在");
        }
        return versionEntity;
    }

    private PipelineDetailVO toDetail(Pipeline pipeline, PipelineVersion version) {
        PipelineDetailVO vo = new PipelineDetailVO();
        vo.setId(pipeline.getId());
        vo.setAppId(pipeline.getAppId());
        vo.setCode(pipeline.getCode());
        vo.setName(pipeline.getName());
        vo.setStatus(pipeline.getStatus());
        vo.setCurrentVersion(pipeline.getCurrentVersion());
        vo.setDescription(pipeline.getDescription());
        vo.setCreateTime(pipeline.getCreateTime());
        vo.setTriggers(parseTriggers(pipeline.getTriggerConfig()));
        vo.setDefinition(parseDefinition(version.getDefinition()));
        vo.setLocked(FlagEnum.YES.getCode().equals(version.getLocked()));
        return vo;
    }

    private PipelineDefinition parseDefinition(String json) {
        if (StrUtil.isBlank(json)) {
            return new PipelineDefinition();
        }
        return JsonUtil.toBean(json, PipelineDefinition.class);
    }

    private List<TriggerRule> parseTriggers(String json) {
        if (StrUtil.isBlank(json)) {
            return Collections.emptyList();
        }
        TriggerRule[] rules = JsonUtil.toBean(json, TriggerRule[].class);
        return rules == null ? Collections.emptyList() : Arrays.asList(rules);
    }

    private String serializeTriggers(List<TriggerRule> triggers) {
        return triggers == null || triggers.isEmpty() ? null : JsonUtil.toJson(triggers);
    }

    private String pretty(String json) {
        if (StrUtil.isBlank(json)) {
            return "";
        }
        return JsonUtil.readTree(json).toPrettyString();
    }
}
