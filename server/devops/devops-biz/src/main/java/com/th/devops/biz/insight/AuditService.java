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
        AuditLog auditLog = new AuditLog();
        auditLog.setAction(action);
        auditLog.setTarget(target);
        auditLog.setTargetId(targetId == null ? null : StrUtil.toStr(targetId));
        auditLog.setBeforeValue(toJson(before));
        auditLog.setAfterValue(toJson(after));
        AuthUser user = AuthUtil.getUser();
        if (user != null) {
            auditLog.setUserId(user.getId());
            auditLog.setUserAccount(user.getAccount());
        }
        auditLog.setIp(currentIp());
        try {
            auditLogMapper.insert(auditLog);
        } catch (Exception e) {
            // 审计失败不能反向影响业务主流程
            log.error("Failed to write audit log, action={}, target={}", action, target, e);
        }
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return JsonUtil.toJson(value);
        } catch (Exception e) {
            return null;
        }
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
