package com.th.devops.biz.pipeline;

import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.StrUtil;
import com.th.devops.api.dto.pipeline.TriggerRule;
import com.th.devops.biz.git.WebhookEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;

import java.util.Arrays;
import java.util.List;

/**
 * 触发规则匹配
 */
@Slf4j
@Component
public class TriggerRuleMatcher {

    private final AntPathMatcher matcher = new AntPathMatcher();

    /**
     * 判断事件是否命中流水线触发规则
     *
     * @param triggerConfig 规则 JSON
     * @param event         事件
     * @return 是否命中
     */
    /**
     * 是否配置了路径过滤，用于决定是否需要拉取 MR/Tag 变更文件
     *
     * @param triggerConfig 规则 JSON
     * @return 是否有路径过滤
     */
    public boolean hasPathFilter(String triggerConfig) {
        return parse(triggerConfig).stream().anyMatch(rule -> StrUtil.isNotBlank(rule.getPathFilter()));
    }

    public boolean matches(String triggerConfig, WebhookEvent event) {
        List<TriggerRule> rules = parse(triggerConfig);
        if (rules.isEmpty()) {
            // 未配置规则视为接收 push/MR/tag 全部事件
            return true;
        }
        for (TriggerRule rule : rules) {
            if (rule.getEventType() != null && !rule.getEventType().equals(event.getTriggerType())) {
                continue;
            }
            String branchPattern = StrUtil.isBlank(rule.getBranchPattern()) ? "**" : rule.getBranchPattern();
            String branch = event.getTag() != null ? event.getTag() : event.getBranch();
            if (branch == null || !matcher.match(branchPattern, branch)) {
                continue;
            }
            if (StrUtil.isNotBlank(rule.getPathFilter())
                    && !event.getChangedPaths().isEmpty()
                    && event.getChangedPaths().stream().noneMatch(path -> matcher.match(rule.getPathFilter(), path))) {
                continue;
            }
            return true;
        }
        log.debug("Webhook not matched, event={}, branch={}", event.getEvent(), event.getBranch());
        return false;
    }

    private List<TriggerRule> parse(String json) {
        if (StrUtil.isBlank(json)) {
            return List.of();
        }
        try {
            TriggerRule[] rules = JsonUtil.toBean(json, TriggerRule[].class);
            return rules == null ? List.of() : Arrays.asList(rules);
        } catch (Exception e) {
            log.warn("Invalid trigger config, ignore rules", e);
            return List.of();
        }
    }
}
