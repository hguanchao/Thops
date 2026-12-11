package com.th.devops.biz.git;

import com.th.devops.api.vo.CommitVO;
import com.th.devops.api.enums.RepoTypeEnum;

import java.util.List;
import java.util.Map;

/**
 * 代码源统一抽象
 */
public interface GitProvider {

    /**
     * 支持的代码源类型
     *
     * @return 类型
     */
    RepoTypeEnum type();

    /**
     * 测试连通性并返回默认分支
     *
     * @param repoUrl 仓库地址
     * @param token   AccessToken
     * @return 默认分支
     */
    String testConnection(String repoUrl, String token);

    /**
     * 分支列表
     *
     * @param repoUrl 仓库地址
     * @param token   AccessToken
     * @return 分支名
     */
    List<String> listBranches(String repoUrl, String token);

    /**
     * 最近提交
     *
     * @param repoUrl 仓库地址
     * @param token   AccessToken
     * @param branch  分支
     * @param limit   数量
     * @return 提交
     */
    List<CommitVO> listCommits(String repoUrl, String token, String branch, int limit);

    /**
     * 解析 Webhook
     *
     * @param headers 请求头，key 小写
     * @param body    原始报文
     * @return 事件
     */
    WebhookEvent parseWebhook(Map<String, String> headers, String body);

    /**
     * 拉取 MR/Tag 事件涉及的变更文件，供路径过滤
     *
     * @param repoUrl 仓库地址
     * @param token   AccessToken
     * @param event   事件
     * @return 文件路径；无法获取时返回空列表
     */
    List<String> changedPaths(String repoUrl, String token, WebhookEvent event);

    /**
     * 拉取代码 diff
     *
     * @param repoUrl 仓库地址
     * @param token   AccessToken
     * @param baseSha 基线 commit，可空表示用 head 的父提交
     * @param headSha 目标 commit
     * @return diff；无法获取时 files 为空
     */
    CodeDiff diff(String repoUrl, String token, String baseSha, String headSha);

    /**
     * 验签
     *
     * @param secret  应用 webhook 密钥
     * @param headers 请求头，key 小写
     * @param body    原始报文
     * @return 是否通过
     */
    boolean verifyWebhook(String secret, Map<String, String> headers, String body);
}
