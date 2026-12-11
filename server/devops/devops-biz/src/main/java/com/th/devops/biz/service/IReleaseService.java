package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.devops.api.dto.ReleaseSubmitDTO;
import com.th.devops.api.dto.query.ReleaseQuery;
import com.th.devops.api.entity.Artifact;
import com.th.devops.api.entity.Run;
import com.th.devops.api.vo.ReleaseDetailVO;
import com.th.devops.api.vo.ReleaseVO;

/**
 * 发布服务
 */
public interface IReleaseService {

    /**
     * 提交发布
     *
     * @param body 表单
     * @return 发布id
     */
    Long submit(ReleaseSubmitDTO body);

    /**
     * 流水线生产发布阶段创建发布单
     *
     * @param run       来源运行
     * @param envId     生产环境id
     * @param artifact  本次运行制品
     * @param changeDesc 变更说明
     * @return 发布单id
     */
    Long createFromRun(Run run, Long envId, Artifact artifact, String changeDesc);

    /**
     * 审批通过
     *
     * @param approvalId 审批id
     * @param comment    意见
     * @return 是否成功
     */
    boolean approve(Long approvalId, String comment);

    /**
     * 审批拒绝
     *
     * @param approvalId 审批id
     * @param comment    意见
     * @return 是否成功
     */
    boolean reject(Long approvalId, String comment);

    /**
     * 一键回滚
     *
     * @param releaseId 发布id
     * @param comment   备注
     * @return 回滚发布id
     */
    Long rollback(Long releaseId, String comment);

    /**
     * 取消发布
     *
     * @param releaseId 发布id
     * @return 是否成功
     */
    boolean cancel(Long releaseId);

    /**
     * 分页
     *
     * @param body 查询
     * @return 分页
     */
    IPage<ReleaseVO> pageList(ReleaseQuery body);

    /**
     * 详情
     *
     * @param id 发布id
     * @return 详情
     */
    ReleaseDetailVO detail(Long id);

    /**
     * 启动执行（审批通过后调用）
     *
     * @param releaseId 发布id
     */
    void startExecution(Long releaseId);
}
