package com.th.devops.biz.insight;

import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.security.model.AuthUser;
import com.th.common.security.utils.AuthUtil;
import com.th.common.web.utils.WebUtil;
import com.th.devops.api.entity.AuditLog;
import com.th.devops.biz.mapper.AuditLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;

/**
 * 审计写入，只追加
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogMapper auditLogMapper;

    /**
     * 写入审计
     *
     * @param action   动作
     * @param target   对象
     * @param targetId 对象id
     * @param before   变更前
     * @param after    变更后
     */
    public void record(String action, String target, Object targetId, Object before, Object after) {
        record(action, target, targetId, before, after, currentIp());
    }

    /**
     * 写入审计，指定来源IP
     *
     * @param action   动作
     * @param target   对象
     * @param targetId 对象id
     * @param before   变更前
     * @param after    变更后
     * @param ip       来源IP
     */
    public void record(String action, String target, Object targetId, Object before, Object after, String ip) {
        AuditLog auditLog = new AuditLog();
        auditLog.setAction(action);
        auditLog.setTarget(target);
        auditLog.setTargetId(targetId == null ? null : StrUtil.toStr(targetId));
        auditLog.setBeforeValue(maskJson(before));
        auditLog.setAfterValue(maskJson(after));
        AuthUser user = AuthUtil.getUser();
        if (user != null) {
            auditLog.setUserId(user.getId());
            auditLog.setUserAccount(user.getAccount());
        }
        auditLog.setIp(ip);
        try {
            auditLogMapper.insert(auditLog);
        } catch (Exception e) {
            // 审计失败不能反向影响业务主流程
            log.error("Failed to write audit log, action={}, target={}", action, target, e);
        }
    }

    private String maskJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            Object parsed = JsonUtil.toBean(JsonUtil.toJson(value), Object.class);
            return JsonUtil.toJson(maskValue(parsed));
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private Object maskValue(Object value) {
        if (value instanceof java.util.Map<?, ?> map) {
            java.util.Map<String, Object> result = new java.util.LinkedHashMap<>();
            map.forEach((key, item) -> {
                String name = String.valueOf(key);
                result.put(name, com.th.devops.biz.util.MaskUtil.isSensitiveKey(name)
                        ? "******" : maskValue(item));
            });
            return result;
        }
        if (value instanceof java.util.List<?> list) {
            return list.stream().map(this::maskValue).toList();
        }
        return value;
    }

    private String currentIp() {
        try {
            if (RequestContextHolder.getRequestAttributes() == null) {
                return null;
            }
            HttpServletRequest request = WebUtil.getRequest();
            return WebUtil.getIp(request);
        } catch (Exception e) {
            return null;
        }
    }
}
