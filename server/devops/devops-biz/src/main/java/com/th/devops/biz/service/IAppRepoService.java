package com.th.devops.biz.service;

import com.th.devops.api.dto.AppRepoBindDTO;
import com.th.devops.api.vo.CommitVO;
import com.th.devops.api.vo.WebhookVO;

import java.util.List;

/**
 * 应用代码源绑定与浏览
 */
public interface IAppRepoService {

    /**
     * 分支列表
     *
     * @param appId 应用id
     * @return 分支
     */
    List<String> branches(Long appId);

    /**
     * 最近提交
     *
     * @param appId  应用id
     * @param branch 分支
     * @return 提交
     */
    List<CommitVO> commits(Long appId, String branch);

    /**
     * 绑定代码源
     *
     * @param body 绑定参数
     * @return 是否成功
     */
    boolean bind(AppRepoBindDTO body);

    /**
     * 生成 webhook 密钥与地址
     *
     * @param appId 应用id
     * @return webhook 配置
     */
    WebhookVO generateWebhook(Long appId);
}
