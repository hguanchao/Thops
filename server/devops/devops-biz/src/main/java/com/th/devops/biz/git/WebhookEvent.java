package com.th.devops.biz.git;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 解析后的 Webhook 事件
 */
@Data
public class WebhookEvent {

    /**
     * 投递唯一标识，用于去重
     */
    private String deliveryId;

    /**
     * 触发方式，见 TriggerTypeEnum
     */
    private Integer triggerType;

    private String branch;

    private String commitSha;

    /**
     * 对比基线 commit
     */
    private String baseSha;

    private String commitMessage;

    private String author;

    private String tag;

    /**
     * MR/PR 编号，用于拉取变更文件
     */
    private String changeNumber;

    private List<String> changedPaths = new ArrayList<>();

    /**
     * 原始事件名，便于排查
     */
    private String event;
}
