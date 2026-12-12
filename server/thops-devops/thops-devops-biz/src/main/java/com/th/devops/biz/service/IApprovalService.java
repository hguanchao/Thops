package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.devops.api.dto.ApprovalHandleDTO;
import com.th.devops.api.dto.query.ApprovalQuery;
import com.th.devops.api.entity.Approval;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.Release;
import com.th.devops.api.entity.Run;
import com.th.devops.api.entity.RunStage;
import com.th.devops.api.vo.ApprovalVO;
import com.th.devops.biz.approval.ApprovalHandleResult;

import java.util.List;

/**
 * 审批服务
 */
public interface IApprovalService {

    /**
     * 创建发布审批
     *
     * @param release 发布单
     * @param env     环境
     */
    void createForRelease(Release release, AppEnv env);

    /**
     * 创建运行审批
     *
     * @param run   运行
     * @param stage 阶段
     */
    void createForRun(Run run, RunStage stage, Long envId);

    /**
     * 创建门禁豁免审批
     *
     * @param release 发布单
     * @param env     环境
     * @param metric  指标
     * @param reason  原因
     * @return 审批id
     */
    Long createExempt(Release release, AppEnv env, Integer metric, String reason);

    /**
     * 分页
     *
     * @param body 查询
     * @return 分页
     */
    IPage<ApprovalVO> pageList(ApprovalQuery body);

    /**
     * 详情
     *
     * @param id 审批id
     * @return 详情
     */
    ApprovalVO detail(Long id);

    /**
     * 平台处理
     *
     * @param body 处理参数
     * @return 结果
     */
    ApprovalHandleResult handle(ApprovalHandleDTO body);

    /**
     * IM 回调
     *
     * @param channel    渠道
     * @param approvalId 审批id
     * @param action     approve/reject
     * @param sign       签名
     * @param userId     处理人
     * @param comment    意见
     * @return 结果
     */
    ApprovalHandleResult callback(String channel, Long approvalId, String action, String sign,
                                  Long userId, String comment);

    /**
     * 审批过期扫描
     */
    void expire();

    /**
     * 发布单审批记录
     *
     * @param releaseId 发布id
     * @return 审批
     */
    List<Approval> listByRelease(Long releaseId);
}
