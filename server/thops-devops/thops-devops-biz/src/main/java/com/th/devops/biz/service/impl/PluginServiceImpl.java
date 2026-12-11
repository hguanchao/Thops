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
import com.th.devops.api.dto.PluginDTO;
import com.th.devops.api.dto.PluginGrantDTO;
import com.th.devops.api.dto.PluginPublishDTO;
import com.th.devops.api.dto.PluginVersionDTO;
import com.th.devops.api.dto.query.PluginQuery;
import com.th.devops.api.entity.Plugin;
import com.th.devops.api.entity.PluginGrant;
import com.th.devops.api.entity.PluginVersion;
import com.th.devops.api.entity.Project;
import com.th.devops.api.enums.PluginScopeEnum;
import com.th.devops.api.enums.PluginStatusEnum;
import com.th.devops.api.vo.PluginDetailVO;
import com.th.devops.api.vo.PluginGrantVO;
import com.th.devops.api.vo.PluginMarketVO;
import com.th.devops.api.vo.PluginVersionVO;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.PluginGrantMapper;
import com.th.devops.biz.mapper.PluginMapper;
import com.th.devops.biz.mapper.PluginVersionMapper;
import com.th.devops.biz.mapper.ProjectMapper;
import com.th.devops.biz.service.IPluginService;
import com.th.devops.biz.util.JsonSchemaValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务市场服务实现
 */
@Service
@RequiredArgsConstructor
public class PluginServiceImpl extends ServiceImpl<PluginMapper, Plugin> implements IPluginService {

    private final PluginVersionMapper versionMapper;
    private final PluginGrantMapper grantMapper;
    private final ProjectMapper projectMapper;
    private final AuditService auditService;

    @Override
    public IPage<PluginMarketVO> pageList(PluginQuery body) {
        LambdaQueryWrapper<Plugin> wrapper = Wrappers.<Plugin>lambdaQuery()
                .and(StrUtil.isNotBlank(body.getKeyword()), q -> q.like(Plugin::getName, body.getKeyword())
                        .or().like(Plugin::getCode, body.getKeyword()))
                .eq(StrUtil.isNotBlank(body.getCategory()), Plugin::getCategory, body.getCategory())
                .eq(StrUtil.isNotBlank(body.getScope()), Plugin::getScope, body.getScope())
                .eq(ObjUtil.isNotEmpty(body.getStatus()), Plugin::getStatus, body.getStatus())
                .orderByDesc(Plugin::getUsageCount).orderByDesc(Plugin::getRating).orderByAsc(Plugin::getId);
        IPage<Plugin> page = page(Page.create(body), wrapper);
        IPage<PluginMarketVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        Map<Long, String> latest = latestVersions(page.getRecords());
        result.setRecords(page.getRecords().stream().map(plugin -> {
            PluginMarketVO vo = BeanUtil.copy(plugin, PluginMarketVO.class);
            vo.setLatestVersion(latest.get(plugin.getId()));
            return vo;
        }).toList());
        return result;
    }

    @Override
    public PluginDetailVO detail(Long id) {
        Plugin plugin = requirePlugin(id);
        PluginDetailVO vo = BeanUtil.copy(plugin, PluginDetailVO.class);
        List<PluginVersion> versions = versionMapper.selectList(Wrappers.<PluginVersion>lambdaQuery()
                .eq(PluginVersion::getPluginId, id).orderByDesc(PluginVersion::getCreateTime));
        vo.setVersions(versions.stream().map(version -> {
            PluginVersionVO item = BeanUtil.copy(version, PluginVersionVO.class);
            return item;
        }).toList());
        vo.setProjectIds(grantMapper.selectList(Wrappers.<PluginGrant>lambdaQuery()
                .eq(PluginGrant::getPluginId, id)).stream().map(PluginGrant::getProjectId).distinct().toList());
        return vo;
    }

    @Override
    public List<PluginGrantVO> grants(Long pluginId) {
        requirePlugin(pluginId);
        return grantMapper.selectList(Wrappers.<PluginGrant>lambdaQuery()
                .eq(PluginGrant::getPluginId, pluginId)).stream().map(grant -> {
            PluginGrantVO vo = new PluginGrantVO();
            vo.setId(grant.getId());
            vo.setPluginId(grant.getPluginId());
            vo.setProjectId(grant.getProjectId());
            Project project = projectMapper.selectById(grant.getProjectId());
            vo.setProjectName(project == null ? null : project.getName());
            return vo;
        }).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(PluginDTO body) {
        String scope = StrUtil.isBlank(body.getScope()) ? PluginScopeEnum.OFFICIAL.getCode() : body.getScope();
        if (!PluginScopeEnum.valid(scope)) {
            throw new ServiceException("插件范围不合法");
        }
        long count = count(Wrappers.<Plugin>lambdaQuery().eq(Plugin::getCode, body.getCode())
                .ne(ObjUtil.isNotEmpty(body.getId()), Plugin::getId, body.getId()));
        if (count > 0) {
            throw new ServiceException("插件编码[" + body.getCode() + "]已存在");
        }
        Plugin existing = ObjUtil.isEmpty(body.getId()) ? null : getById(body.getId());
        if (ObjUtil.isNotEmpty(body.getId()) && existing == null) {
            throw new ServiceException("插件不存在");
        }
        Plugin plugin = BeanUtil.copy(body, Plugin.class);
        plugin.setScope(scope);
        plugin.setOfficial(body.getOfficial() == null ? (PluginScopeEnum.OFFICIAL.getCode().equals(scope) ? 1 : 0)
                : body.getOfficial());
        plugin.setStatus(body.getStatus() == null ? PluginStatusEnum.ONLINE.getCode() : body.getStatus());
        if (!PluginStatusEnum.valid(plugin.getStatus())) {
            throw new ServiceException("插件状态不合法");
        }
        boolean success = saveOrUpdate(plugin);
        if (success) {
            auditService.record("save", "plugin", plugin.getId(), existing, plugin);
        }
        return success;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean offline(Long id) {
        Plugin plugin = requirePlugin(id);
        plugin.setStatus(PluginStatusEnum.OFFLINE.getCode());
        boolean success = updateById(plugin);
        if (success) {
            auditService.record("offline", "plugin", id, null, plugin);
        }
        return success;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean rate(Long id, BigDecimal rating) {
        if (rating == null || rating.compareTo(BigDecimal.ZERO) < 0 || rating.compareTo(BigDecimal.valueOf(5)) > 0) {
            throw new ServiceException("评分须在 0 到 5 之间");
        }
        Plugin plugin = requirePlugin(id);
        plugin.setRating(rating);
        boolean success = updateById(plugin);
        if (success) {
            auditService.record("rate", "plugin", id, null, plugin);
        }
        return success;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addVersion(PluginVersionDTO body) {
        requirePlugin(body.getPluginId());
        long count = versionMapper.selectCount(Wrappers.<PluginVersion>lambdaQuery()
                .eq(PluginVersion::getPluginId, body.getPluginId()).eq(PluginVersion::getVersion, body.getVersion()));
        if (count > 0) {
            throw new ServiceException("插件版本[" + body.getVersion() + "]已存在，版本不可变");
        }
        checkSchema(body.getParamSchema());
        PluginVersion version = BeanUtil.copy(body, PluginVersion.class);
        versionMapper.insert(version);
        auditService.record("addVersion", "pluginVersion", version.getId(), null, version);
        return version.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean grant(PluginGrantDTO body) {
        requirePlugin(body.getPluginId());
        if (projectMapper.selectById(body.getProjectId()) == null) {
            throw new ServiceException("项目不存在");
        }
        long count = grantMapper.selectCount(Wrappers.<PluginGrant>lambdaQuery()
                .eq(PluginGrant::getPluginId, body.getPluginId()).eq(PluginGrant::getProjectId, body.getProjectId()));
        if (count > 0) {
            throw new ServiceException("插件已授权给该项目");
        }
        PluginGrant grant = new PluginGrant();
        grant.setPluginId(body.getPluginId());
        grant.setProjectId(body.getProjectId());
        boolean success = grantMapper.insert(grant) > 0;
        if (success) {
            auditService.record("grant", "pluginGrant", grant.getId(), null, grant);
        }
        return success;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean revoke(Long id) {
        PluginGrant grant = grantMapper.selectById(id);
        if (grant == null) {
            throw new ServiceException("授权记录不存在");
        }
        boolean success = grantMapper.deleteById(id) > 0;
        if (success) {
            auditService.record("revoke", "pluginGrant", id, grant, null);
        }
        return success;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long publish(PluginPublishDTO body) {
        String scope = StrUtil.isBlank(body.getScope()) ? PluginScopeEnum.THIRD_PARTY.getCode() : body.getScope();
        if (!PluginScopeEnum.valid(scope)) {
            throw new ServiceException("插件范围不合法");
        }
        checkSchema(body.getParamSchema());
        Plugin plugin = getOne(Wrappers.<Plugin>lambdaQuery().eq(Plugin::getCode, body.getCode()));
        if (plugin == null) {
            plugin = new Plugin();
            plugin.setCode(body.getCode());
            plugin.setName(body.getName());
            plugin.setScope(scope);
            plugin.setOfficial(PluginScopeEnum.OFFICIAL.getCode().equals(scope) ? 1 : 0);
            plugin.setStatus(PluginStatusEnum.ONLINE.getCode());
            plugin.setCategory(body.getCategory());
            plugin.setStageTypes(body.getStageTypes());
            plugin.setDescription(body.getDescription());
            save(plugin);
        } else {
            plugin.setName(body.getName());
            plugin.setCategory(body.getCategory());
            plugin.setStageTypes(body.getStageTypes());
            plugin.setDescription(body.getDescription());
            updateById(plugin);
        }
        PluginVersionDTO version = new PluginVersionDTO();
        version.setPluginId(plugin.getId());
        version.setVersion(body.getVersion());
        version.setParamSchema(body.getParamSchema());
        version.setImage(body.getImage());
        version.setRemark(body.getRemark());
        return addVersion(version);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recordUsage(String code, Long projectId) {
        Plugin plugin = getOne(Wrappers.<Plugin>lambdaQuery().eq(Plugin::getCode, code));
        if (plugin == null) {
            return;
        }
        plugin.setUsageCount((plugin.getUsageCount() == null ? 0L : plugin.getUsageCount()) + 1);
        updateById(plugin);
    }

    private Plugin requirePlugin(Long id) {
        Plugin plugin = getById(id);
        if (plugin == null) {
            throw new ServiceException("插件不存在");
        }
        return plugin;
    }

    private void checkSchema(String schema) {
        if (StrUtil.isBlank(schema)) {
            return;
        }
        try {
            JsonUtil.toBean(schema, Map.class);
        } catch (Exception e) {
            throw new ServiceException("参数 JSON Schema 格式不合法");
        }
        String error = JsonSchemaValidator.validate(Map.of(), schema);
        if (error != null && !error.contains("不能为空")) {
            throw new ServiceException("参数 JSON Schema 不合法：" + error);
        }
    }

    private Map<Long, String> latestVersions(List<Plugin> plugins) {
        Map<Long, String> result = new HashMap<>();
        if (CollUtil.isEmpty(plugins)) {
            return result;
        }
        List<Long> ids = plugins.stream().map(Plugin::getId).toList();
        for (PluginVersion version : versionMapper.selectList(Wrappers.<PluginVersion>lambdaQuery()
                .in(PluginVersion::getPluginId, ids))) {
            result.merge(version.getPluginId(), version.getVersion(),
                    (current, candidate) -> current.compareTo(candidate) >= 0 ? current : candidate);
        }
        return result;
    }
}
