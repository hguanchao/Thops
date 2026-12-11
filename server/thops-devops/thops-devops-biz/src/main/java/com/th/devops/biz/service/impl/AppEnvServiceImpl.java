package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.jdbc.provider.Page;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.dto.AppEnvDTO;
import com.th.devops.api.dto.query.AppEnvQuery;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.DeployTarget;
import com.th.devops.api.entity.Env;
import com.th.devops.api.enums.ScriptModeEnum;
import com.th.devops.api.enums.TargetTypeEnum;
import com.th.devops.api.vo.AppEnvVO;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.DeployTargetMapper;
import com.th.devops.biz.mapper.EnvMapper;
import com.th.devops.biz.service.IAppEnvService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 应用-环境绑定实现
 */
@Service
@RequiredArgsConstructor
public class AppEnvServiceImpl extends ServiceImpl<AppEnvMapper, AppEnv> implements IAppEnvService {

    private final AppMapper appMapper;
    private final EnvMapper envMapper;
    private final DeployTargetMapper deployTargetMapper;
    private final CipherTemplate cipherTemplate;
    private final AuditService auditService;

    @Override
    public IPage<AppEnvVO> pageList(AppEnvQuery body) {
        IPage<AppEnv> page = page(Page.create(body), Wrappers.<AppEnv>lambdaQuery()
                .eq(ObjUtil.isNotEmpty(body.getAppId()), AppEnv::getAppId, body.getAppId())
                .eq(ObjUtil.isNotEmpty(body.getEnvId()), AppEnv::getEnvId, body.getEnvId())
                .orderByDesc(AppEnv::getCreateTime));
        IPage<AppEnvVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        if (CollUtil.isEmpty(page.getRecords())) {
            result.setRecords(List.of());
            return result;
        }
        Map<Long, App> apps = appMapper.selectBatchIds(page.getRecords().stream()
                        .map(AppEnv::getAppId).distinct().toList())
                .stream().collect(Collectors.toMap(App::getId, Function.identity()));
        Map<Long, Env> envs = envMapper.selectBatchIds(page.getRecords().stream()
                        .map(AppEnv::getEnvId).distinct().toList())
                .stream().collect(Collectors.toMap(Env::getId, Function.identity()));
        List<Long> targetIds = page.getRecords().stream().map(AppEnv::getTargetId)
                .filter(ObjUtil::isNotEmpty).distinct().toList();
        Map<Long, DeployTarget> targets = targetIds.isEmpty() ? Map.of()
                : deployTargetMapper.selectBatchIds(targetIds).stream()
                .collect(Collectors.toMap(DeployTarget::getId, Function.identity()));
        result.setRecords(page.getRecords().stream().map(item -> toVO(item, apps, envs, targets)).toList());
        return result;
    }

    @Override
    public boolean save(AppEnvDTO body) {
        App app = appMapper.selectById(body.getAppId());
        if (app == null) {
            throw new ServiceException("应用不存在");
        }
        Env env = envMapper.selectById(body.getEnvId());
        if (env == null) {
            throw new ServiceException("环境不存在");
        }
        DeployTarget target;
        if (body.getTargetId() != null) {
            target = deployTargetMapper.selectById(body.getTargetId());
            if (target == null || !env.getId().equals(target.getEnvId())) {
                throw new ServiceException("部署目标不属于该环境");
            }
        } else {
            target = deployTargetMapper.selectOne(Wrappers.<DeployTarget>lambdaQuery()
                    .eq(DeployTarget::getEnvId, env.getId()).orderByAsc(DeployTarget::getCreateTime).last("limit 1"));
            if (target == null) {
                throw new ServiceException("环境尚未配置部署目标");
            }
        }
        Map<String, Object> params = body.getDeployParams() == null ? Map.of() : body.getDeployParams();
        validateParams(TargetTypeEnum.of(target.getType()), params);
        AppEnv existing = getByAppEnv(body.getAppId(), body.getEnvId());
        AppEnv appEnv = existing == null ? new AppEnv() : existing;
        int scriptMode = body.getScriptMode() == null ? ScriptModeEnum.TASK.getCode() : body.getScriptMode();
        if (ScriptModeEnum.of(scriptMode) == null) {
            throw new ServiceException("脚本来源不合法");
        }
        String shell = StrUtil.isBlank(body.getScriptShell()) ? "bash" : body.getScriptShell().trim();
        if (!"bash".equals(shell) && !"sh".equals(shell)) {
            throw new ServiceException("脚本解释器只支持 bash 或 sh");
        }
        String scriptCipher = existing == null ? null : existing.getScriptCipher();
        if (scriptMode == ScriptModeEnum.REMOTE_PATH.getCode()) {
            if (StrUtil.isBlank(body.getScriptPath())) {
                throw new ServiceException("远程脚本路径不能为空");
            }
            scriptCipher = null;
        } else if (scriptMode == ScriptModeEnum.INLINE.getCode()) {
            if (StrUtil.isNotBlank(body.getScript())) {
                scriptCipher = cipherTemplate.encrypt(body.getScript());
            } else if (StrUtil.isBlank(scriptCipher)) {
                throw new ServiceException("手动脚本内容不能为空");
            }
        } else {
            scriptCipher = null;
        }
        appEnv.setAppId(body.getAppId());
        appEnv.setEnvId(body.getEnvId());
        appEnv.setTargetId(target.getId());
        appEnv.setDeployParams(JsonUtil.toJson(params));
        appEnv.setScriptMode(scriptMode);
        appEnv.setScriptPath(scriptMode == ScriptModeEnum.REMOTE_PATH.getCode() ? body.getScriptPath().trim() : null);
        appEnv.setScriptCipher(scriptCipher);
        appEnv.setScriptShell(shell);
        appEnv.setContinueOnError(body.getContinueOnError() == null ? 0 : body.getContinueOnError());
        boolean isSuccess = saveOrUpdate(appEnv);
        if (isSuccess) {
            auditService.record("save", "appEnv", appEnv.getId(), existing, appEnv);
        }
        return isSuccess;
    }

    @Override
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的绑定");
        }
        List<AppEnv> bindings = listByIds(ids);
        boolean removed = removeByIds(ids);
        if (removed) {
            for (AppEnv binding : bindings) {
                auditService.record("deleted", "appEnv", binding.getId(), binding, null);
            }
        }
        return removed;
    }

    @Override
    public AppEnv getByAppEnv(Long appId, Long envId) {
        return getOne(Wrappers.<AppEnv>lambdaQuery()
                .eq(AppEnv::getAppId, appId).eq(AppEnv::getEnvId, envId));
    }

    private void validateParams(TargetTypeEnum type, Map<String, Object> params) {
        if (type == null) {
            throw new ServiceException("部署目标类型不合法");
        }
        switch (type) {
            case SSH -> require(params, "targetDir", "SSH 部署需要目标目录");
            case DOCKER -> require(params, "container", "Docker 部署需要容器名");
            case K8S -> {
                require(params, "namespace", "K8s 部署需要命名空间");
                require(params, "workload", "K8s 部署需要工作负载名");
                require(params, "container", "K8s 部署需要容器名");
            }
        }
    }

    private void require(Map<String, Object> params, String key, String message) {
        Object value = params.get(key);
        if (value == null || StrUtil.isBlank(String.valueOf(value))) {
            throw new ServiceException(message);
        }
    }

    private AppEnvVO toVO(AppEnv appEnv, Map<Long, App> apps, Map<Long, Env> envs,
                          Map<Long, DeployTarget> targets) {
        AppEnvVO vo = new AppEnvVO();
        vo.setId(appEnv.getId());
        vo.setAppId(appEnv.getAppId());
        vo.setEnvId(appEnv.getEnvId());
        vo.setTargetId(appEnv.getTargetId());
        App app = apps.get(appEnv.getAppId());
        if (app != null) {
            vo.setAppName(app.getName());
        }
        Env env = envs.get(appEnv.getEnvId());
        if (env != null) {
            vo.setEnvCode(env.getCode());
            vo.setEnvName(env.getName());
            vo.setEnvType(env.getType());
        }
        DeployTarget target = targets.get(appEnv.getTargetId());
        if (target != null) {
            vo.setTargetName(target.getName());
        }
        if (StrUtil.isNotBlank(appEnv.getDeployParams())) {
            Map<String, Object> params = JsonUtil.toBean(appEnv.getDeployParams(), Map.class);
            vo.setDeployParams(params == null ? new HashMap<>() : params);
        }
        vo.setScriptMode(appEnv.getScriptMode());
        vo.setScriptPath(appEnv.getScriptPath());
        vo.setScriptConfigured(StrUtil.isNotBlank(appEnv.getScriptCipher()));
        vo.setScriptShell(appEnv.getScriptShell());
        vo.setContinueOnError(appEnv.getContinueOnError());
        return vo;
    }
}
