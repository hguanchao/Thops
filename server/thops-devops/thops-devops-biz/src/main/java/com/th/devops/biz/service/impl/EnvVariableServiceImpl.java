package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.jdbc.provider.Page;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.dto.EnvVariableDTO;
import com.th.devops.api.dto.query.EnvVariableQuery;
import com.th.devops.api.entity.EnvVariable;
import com.th.devops.api.enums.FlagEnum;
import com.th.devops.api.vo.EnvVariableVO;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.EnvVariableMapper;
import com.th.devops.biz.service.IEnvVariableService;
import com.th.devops.biz.util.MaskUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 环境变量服务实现
 */
@Service
@RequiredArgsConstructor
public class EnvVariableServiceImpl extends ServiceImpl<EnvVariableMapper, EnvVariable>
        implements IEnvVariableService {

    private static final Pattern KEY_PATTERN = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");

    private final CipherTemplate cipherTemplate;
    private final AppEnvMapper appEnvMapper;
    private final AuditService auditService;

    @Override
    public IPage<EnvVariableVO> pageList(EnvVariableQuery body) {
        LambdaQueryWrapper<EnvVariable> wrapper = Wrappers.<EnvVariable>lambdaQuery()
                .eq(ObjUtil.isNotEmpty(body.getEnvId()), EnvVariable::getEnvId, body.getEnvId())
                .eq(StrUtil.isNotBlank(body.getGroupCode()), EnvVariable::getGroupCode, body.getGroupCode())
                .like(StrUtil.isNotBlank(body.getKey()), EnvVariable::getKey, body.getKey())
                .eq(ObjUtil.isNotEmpty(body.getSecret()), EnvVariable::getSecret, body.getSecret())
                .orderByAsc(EnvVariable::getGroupCode).orderByAsc(EnvVariable::getKey);
        IPage<EnvVariable> page = page(Page.create(body), wrapper);
        IPage<EnvVariableVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toVO).toList());
        return result;
    }

    @Override
    public boolean save(EnvVariableDTO body) {
        if (!KEY_PATTERN.matcher(body.getKey()).matches()) {
            throw new ServiceException("变量名须以字母或下划线开头，仅含字母、数字与下划线");
        }
        if (appEnvMapper.selectById(body.getEnvId()) == null) {
            throw new ServiceException("环境不存在");
        }
        String groupCode = StrUtil.isBlank(body.getGroupCode()) ? "default" : body.getGroupCode();
        EnvVariable existing = ObjUtil.isEmpty(body.getId()) ? null : getById(body.getId());
        if (ObjUtil.isNotEmpty(body.getId()) && existing == null) {
            throw new ServiceException("变量不存在");
        }
        long count = count(Wrappers.<EnvVariable>lambdaQuery()
                .eq(EnvVariable::getEnvId, body.getEnvId())
                .eq(EnvVariable::getGroupCode, groupCode)
                .eq(EnvVariable::getKey, body.getKey())
                .ne(ObjUtil.isNotEmpty(body.getId()), EnvVariable::getId, body.getId()));
        if (count > 0) {
            throw new ServiceException("同一变量组下变量[" + body.getKey() + "]已存在");
        }
        EnvVariable variable = BeanUtil.copy(body, EnvVariable.class);
        variable.setGroupCode(groupCode);
        variable.setSecret(body.getSecret() == null ? (existing != null ? existing.getSecret() : 0) : body.getSecret());
        if (body.getValue() != null) {
            variable.setValueCipher(cipherTemplate.encrypt(body.getValue()));
        } else if (existing != null) {
            variable.setValueCipher(existing.getValueCipher());
        } else {
            throw new ServiceException("变量值不能为空");
        }
        // Beancopier 不认 value 字段，避免残留
        variable.setKey(body.getKey());
        boolean isSuccess = saveOrUpdate(variable);
        if (isSuccess) {
            auditService.record("save", "envVariable", variable.getId(), maskView(existing), maskView(variable));
        }
        return isSuccess;
    }

    @Override
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的变量");
        }
        List<EnvVariable> variables = listByIds(ids);
        boolean removed = removeByIds(ids);
        if (removed) {
            for (EnvVariable variable : variables) {
                auditService.record("deleted", "envVariable", variable.getId(), maskView(variable), null);
            }
        }
        return removed;
    }

    @Override
    public List<EnvVariable> listForRun(Long envId) {
        // 按组编码排序，保证同名变量覆盖顺序确定（靠后的组覆盖靠前的组）
        return list(Wrappers.<EnvVariable>lambdaQuery().eq(EnvVariable::getEnvId, envId)
                .orderByAsc(EnvVariable::getGroupCode).orderByAsc(EnvVariable::getKey));
    }

    @Override
    public Map<String, String> resolvedValues(Long envId) {
        Map<String, String> result = new java.util.LinkedHashMap<>();
        if (envId == null) {
            return result;
        }
        for (EnvVariable variable : listForRun(envId)) {
            result.put(variable.getKey(), cipherTemplate.decrypt(variable.getValueCipher()));
        }
        return result;
    }

    @Override
    public List<String> secretValues(Long envId) {
        if (envId == null) {
            return List.of();
        }
        return listForRun(envId).stream()
                .filter(variable -> FlagEnum.YES.getCode().equals(variable.getSecret()))
                .map(variable -> cipherTemplate.decrypt(variable.getValueCipher()))
                .filter(StrUtil::isNotBlank)
                .toList();
    }

    private EnvVariableVO toVO(EnvVariable variable) {
        EnvVariableVO vo = BeanUtil.copy(variable, EnvVariableVO.class);
        if (FlagEnum.YES.getCode().equals(variable.getSecret())) {
            vo.setValue(MaskUtil.maskSecret());
        } else {
            vo.setValue(cipherTemplate.decrypt(variable.getValueCipher()));
        }
        return vo;
    }

    private Map<String, Object> maskView(EnvVariable variable) {
        if (variable == null) {
            return null;
        }
        String value = FlagEnum.YES.getCode().equals(variable.getSecret())
                ? MaskUtil.maskSecret() : cipherTemplate.decrypt(variable.getValueCipher());
        return Map.of("key", variable.getKey(), "groupCode", variable.getGroupCode(),
                "secret", variable.getSecret(), "value", value);
    }
}
