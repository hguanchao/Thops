package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.AuthException;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.http.HttpStatus;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.jdbc.provider.Page;
import com.th.common.security.model.AuthUser;
import com.th.common.security.utils.AuthUtil;
import com.th.common.security.utils.PermUtil;
import com.th.devops.api.dto.EnvDTO;
import com.th.devops.api.dto.env.ApproverConfig;
import com.th.devops.api.dto.query.EnvQuery;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.AppDeploy;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.EnvVariable;
import com.th.devops.api.enums.DeployTypeEnum;
import com.th.devops.api.enums.EnvTypeEnum;
import com.th.devops.api.vo.EnvVO;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.AppDeployMapper;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.EnvVariableMapper;
import com.th.devops.biz.service.IEnvService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 应用环境服务实现
 */
@Service
@RequiredArgsConstructor
public class EnvServiceImpl extends ServiceImpl<AppEnvMapper, AppEnv> implements IEnvService {

    private static final Pattern WINDOW_PATTERN =
            Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d-([01]\\d|2[0-3]):[0-5]\\d$");

    private final AppMapper appMapper;
    private final AppDeployMapper appDeployMapper;
    private final EnvVariableMapper envVariableMapper;
    private final AuditService auditService;

    @Override
    public IPage<EnvVO> pageList(EnvQuery body) {
        LambdaQueryWrapper<AppEnv> wrapper = Wrappers.<AppEnv>lambdaQuery()
                .eq(ObjUtil.isNotEmpty(body.getAppId()), AppEnv::getAppId, body.getAppId())
                .like(StrUtil.isNotBlank(body.getCode()), AppEnv::getCode, body.getCode())
                .like(StrUtil.isNotBlank(body.getName()), AppEnv::getName, body.getName())
                .eq(ObjUtil.isNotEmpty(body.getType()), AppEnv::getType, body.getType())
                .eq(ObjUtil.isNotEmpty(body.getStatus()), AppEnv::getStatus, body.getStatus())
                .orderByAsc(AppEnv::getSort).orderByAsc(AppEnv::getCreateTime);
        IPage<AppEnv> page = page(Page.create(body), wrapper);
        IPage<EnvVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toVO).toList());
        return result;
    }

    @Override
    public List<EnvVO> listAll(Long appId) {
        return list(Wrappers.<AppEnv>lambdaQuery()
                .eq(ObjUtil.isNotEmpty(appId), AppEnv::getAppId, appId)
                .eq(AppEnv::getStatus, 1)
                .orderByAsc(AppEnv::getSort).orderByAsc(AppEnv::getCreateTime))
                .stream().map(this::toVO).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(EnvDTO body) {
        App app = appMapper.selectById(body.getAppId());
        if (app == null) {
            throw new ServiceException("应用不存在");
        }
        EnvTypeEnum type = EnvTypeEnum.of(body.getType());
        if (type == null) {
            throw new ServiceException("环境类型不合法");
        }
        DeployTypeEnum deployType = DeployTypeEnum.of(body.getDeployType());
        if (deployType == null) {
            throw new ServiceException("部署方式不合法");
        }
        if (StrUtil.isNotBlank(body.getReleaseWindow()) && !WINDOW_PATTERN.matcher(body.getReleaseWindow()).matches()) {
            throw new ServiceException("发布窗口格式应为 HH:mm-HH:mm");
        }
        AppEnv existing = ObjUtil.isEmpty(body.getId()) ? null : getById(body.getId());
        if (ObjUtil.isNotEmpty(body.getId()) && existing == null) {
            throw new ServiceException("环境不存在");
        }
        if (existing != null && !existing.getAppId().equals(app.getId())) {
            throw new ServiceException("环境不能变更所属应用");
        }
        long count = count(Wrappers.<AppEnv>lambdaQuery().eq(AppEnv::getAppId, app.getId())
                .eq(AppEnv::getCode, body.getCode())
                .ne(ObjUtil.isNotEmpty(body.getId()), AppEnv::getId, body.getId()));
        if (count > 0) {
            throw new ServiceException("环境编码[" + body.getCode() + "]已存在");
        }
        if (existing != null && !existing.getDeployType().equals(deployType.getCode())
                && appDeployMapper.selectCount(Wrappers.<AppDeploy>lambdaQuery()
                .eq(AppDeploy::getEnvId, existing.getId())) > 0) {
            throw new ServiceException("环境已配置部署，不能变更部署方式");
        }
        // 存量生产环境降级为开发/预发会绕过生产强制审批，必须限平台管理员
        if (existing != null && EnvTypeEnum.PROD.getCode().equals(existing.getType())
                && type != EnvTypeEnum.PROD && !hasProdPolicy()) {
            throw new AuthException(HttpStatus.FORBIDDEN, "生产环境变更类型需平台管理员权限");
        }
        Integer requireApproval = body.getRequireApproval();
        if (type == EnvTypeEnum.PROD) {
            // 生产环境默认强制审批；只有持有 thops:env:prod-policy 的平台管理员可关闭
            if (requireApproval == null) {
                requireApproval = existing != null && existing.getRequireApproval() != null
                        ? existing.getRequireApproval() : 1;
            }
            if (requireApproval == 0 && !hasProdPolicy()) {
                throw new AuthException(HttpStatus.FORBIDDEN, "关闭生产环境审批需平台管理员权限");
            }
        } else if (requireApproval == null) {
            requireApproval = existing != null && existing.getRequireApproval() != null
                    ? existing.getRequireApproval() : 0;
        }
        AppEnv env = BeanUtil.copy(body, AppEnv.class);
        env.setAppId(app.getId());
        env.setRequireApproval(requireApproval);
        env.setType(type.getCode());
        env.setDeployType(deployType.getCode());
        env.setStatus(body.getStatus() == null ? 1 : body.getStatus());
        env.setSort(body.getSort() == null ? 1 : body.getSort());
        env.setApproverConfig(body.getApprovers() == null || body.getApprovers().isEmpty()
                ? null : JsonUtil.toJson(body.getApprovers()));
        env.setGateConfig(body.getGates() == null || body.getGates().isEmpty()
                ? null : JsonUtil.toJson(body.getGates()));
        boolean isSuccess = saveOrUpdate(env);
        if (isSuccess) {
            auditService.record("save", "env", env.getId(), existing, env);
        }
        return isSuccess;
    }

    @Override
    public EnvVO detail(Long id) {
        AppEnv env = getById(id);
        if (env == null) {
            throw new ServiceException("环境不存在");
        }
        return toVO(env);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的环境");
        }
        long deployCount = appDeployMapper.selectCount(Wrappers.<AppDeploy>lambdaQuery()
                .in(AppDeploy::getEnvId, ids));
        if (deployCount > 0) {
            throw new ServiceException("环境已配置部署，请先删除部署配置");
        }
        long variableCount = envVariableMapper.selectCount(Wrappers.<EnvVariable>lambdaQuery()
                .in(EnvVariable::getEnvId, ids));
        if (variableCount > 0) {
            throw new ServiceException("环境已配置环境变量，请先删除环境变量");
        }
        List<AppEnv> envs = listByIds(ids);
        boolean removed = removeByIds(ids);
        if (removed) {
            for (AppEnv env : envs) {
                auditService.record("deleted", "env", env.getId(), env, null);
            }
        }
        return removed;
    }

    private boolean hasProdPolicy() {
        AuthUser user = AuthUtil.getUser();
        return user != null && (ObjUtil.equals(1, user.getIsSuper())
                || PermUtil.matches(user.getPermissions(), "thops:env:prod-policy"));
    }

    private EnvVO toVO(AppEnv env) {
        EnvVO vo = BeanUtil.copy(env, EnvVO.class);
        if (StrUtil.isNotBlank(env.getApproverConfig())) {
            try {
                ApproverConfig[] configs = JsonUtil.toBean(env.getApproverConfig(), ApproverConfig[].class);
                vo.setApprovers(configs == null ? Collections.emptyList() : Arrays.asList(configs));
            } catch (Exception e) {
                vo.setApprovers(Collections.emptyList());
            }
        }
        if (StrUtil.isNotBlank(env.getGateConfig())) {
            try {
                com.th.devops.api.dto.env.GateThreshold[] gates =
                        JsonUtil.toBean(env.getGateConfig(), com.th.devops.api.dto.env.GateThreshold[].class);
                vo.setGates(gates == null ? Collections.emptyList() : Arrays.asList(gates));
            } catch (Exception e) {
                vo.setGates(Collections.emptyList());
            }
        }
        return vo;
    }
}
