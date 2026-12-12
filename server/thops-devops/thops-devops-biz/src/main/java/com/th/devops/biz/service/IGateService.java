package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.devops.api.dto.GateCallbackDTO;
import com.th.devops.api.dto.GateExemptDTO;
import com.th.devops.api.dto.query.GateQuery;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.GateResult;
import com.th.devops.api.entity.Release;
import com.th.devops.api.vo.GateResultVO;

import java.util.List;

/**
 * 门禁服务
 */
public interface IGateService {

    /**
     * 门禁结果分页
     *
     * @param body 查询
     * @return 分页
     */
    IPage<GateResultVO> pageList(GateQuery body);

    /**
     * 构建期门禁回调判定与落库
     *
     * @param body 回调
     * @return 是否通过
     */
    boolean evaluateStage(GateCallbackDTO body);

    /**
     * 发布门禁评估
     *
     * @param release 发布单
     * @param env     环境
     * @return 结果
     */
    List<GateResult> evaluateRelease(Release release, AppEnv env);

    /**
     * 记录冒烟结果
     *
     * @param releaseId 发布id
     * @param passed    是否通过
     * @param detail    明细
     */
    void recordSmoke(Long releaseId, boolean passed, String detail);

    /**
     * 发布是否已有通过门禁记录
     *
     * @param releaseId 发布id
     * @return 是否通过
     */
    boolean releaseGatePassed(Long releaseId);

    /**
     * 是否存在 staging 通过门禁（生产发布前置）
     *
     * @param appId      应用id
     * @param artifactId 制品id
     * @return 是否通过
     */
    boolean hasPassedStagingGate(Long appId, Long artifactId);

    /**
     * 写入豁免门禁结果
     *
     * @param releaseId 发布id
     * @param metric    指标
     */
    void grantExempt(Long releaseId, Integer metric);

    /**
     * 申请门禁豁免
     *
     * @param body 申请
     * @return 审批id
     */
    Long requestExempt(GateExemptDTO body);

    /**
     * 发布门禁结果
     *
     * @param releaseId 发布id
     * @return 结果
     */
    List<GateResult> listByRelease(Long releaseId);
}
