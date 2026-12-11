package com.th.devops.biz.approval;

import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.StrUtil;
import com.th.devops.api.dto.env.ApproverConfig;

import java.util.Arrays;
import java.util.List;

/**
 * 审批人授权判断：当前级别 USER 比对用户id，ROLE 比对角色id
 */
public final class ApprovalAuthorizer {

    private ApprovalAuthorizer() {
    }

    /**
     * 是否允许处理审批
     *
     * @param approverId       审批单上的审批人id
     * @param configs          审批人配置
     * @param level            当前级别
     * @param operatorId       操作人id
     * @param operatorRoleIds  操作人角色id，逗号分隔
     * @return 是否允许
     */
    public static boolean canHandle(Long approverId, List<ApproverConfig> configs, Integer level,
                                    Long operatorId, String operatorRoleIds) {
        if (operatorId == null) {
            return false;
        }
        if (operatorId.equals(approverId)) {
            return true;
        }
        if (CollUtil.isEmpty(configs)) {
            // 未配置审批人时由平台权限码兜底；匿名场景 operatorId 已在上方拒绝
            return true;
        }
        int currentLevel = level == null ? 1 : level;
        if (currentLevel < 1 || currentLevel > configs.size()) {
            return false;
        }
        ApproverConfig config = configs.get(currentLevel - 1);
        if (CollUtil.isEmpty(config.getIds())) {
            return false;
        }
        if ("USER".equalsIgnoreCase(config.getType())) {
            return config.getIds().contains(operatorId);
        }
        if ("ROLE".equalsIgnoreCase(config.getType()) && StrUtil.isNotBlank(operatorRoleIds)) {
            return Arrays.stream(operatorRoleIds.split(","))
                    .map(String::trim)
                    .filter(StrUtil::isNotBlank)
                    .map(value -> {
                        try {
                            return Long.valueOf(value);
                        } catch (NumberFormatException e) {
                            return null;
                        }
                    })
                    .filter(java.util.Objects::nonNull)
                    .anyMatch(config.getIds()::contains);
        }
        return false;
    }

}
