package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.jdbc.base.IService;
import com.th.devops.api.dto.PipelineDTO;
import com.th.devops.api.dto.pipeline.PipelineDefinition;
import com.th.devops.api.dto.query.PipelineQuery;
import com.th.devops.api.entity.Pipeline;
import com.th.devops.api.vo.PipelineDetailVO;
import com.th.devops.api.vo.PipelineVO;
import com.th.devops.api.vo.PipelineVersionVO;
import com.th.devops.api.vo.PluginVO;
import com.th.devops.api.vo.VersionCompareVO;

import java.util.List;

/**
 * 流水线服务
 */
public interface IPipelineService extends IService<Pipeline> {

    /**
     * 分页
     *
     * @param body 查询
     * @return 分页
     */
    IPage<PipelineVO> pageList(PipelineQuery body);

    /**
     * 保存并生成新版本
     *
     * @param body 表单
     * @return 是否成功
     */
    boolean save(PipelineDTO body);

    /**
     * 详情（当前版本）
     *
     * @param id 流水线id
     * @return 详情
     */
    PipelineDetailVO detail(Long id);

    /**
     * 删除
     *
     * @param ids 流水线id
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);

    /**
     * 预览：校验并返回服务端归一化后的 DSL
     *
     * @param body DSL
     * @return DSL
     */
    PipelineDefinition preview(PipelineDTO body);

    /**
     * 版本列表
     *
     * @param pipelineId 流水线id
     * @return 版本
     */
    List<PipelineVersionVO> versionList(Long pipelineId);

    /**
     * 指定版本详情
     *
     * @param pipelineId 流水线id
     * @param version    版本
     * @return 详情
     */
    PipelineDetailVO versionDetail(Long pipelineId, Integer version);

    /**
     * 版本对比
     *
     * @param pipelineId 流水线id
     * @param left       左版本
     * @param right      右版本
     * @return 对比
     */
    VersionCompareVO versionCompare(Long pipelineId, Integer left, Integer right);

    /**
     * 回滚到历史版本（以新版本落库，保留版本链）
     *
     * @param pipelineId 流水线id
     * @param version    目标版本
     * @return 新版本号
     */
    Integer rollbackToVersion(Long pipelineId, Integer version);

    /**
     * 锁定/解锁版本
     *
     * @param pipelineId 流水线id
     * @param version    版本
     * @param locked     是否锁定
     * @return 是否成功
     */
    boolean lock(Long pipelineId, Integer version, Integer locked);

    /**
     * 可用插件（内置 + 项目已授权的市场插件）
     *
     * @param pipelineId 流水线id，为空时只返回内置插件
     * @return 插件
     */
    List<PluginVO> plugins(Long pipelineId);

    /**
     * 取指定版本 DSL，version 为空取当前版本
     *
     * @param pipelineId 流水线id
     * @param version    版本
     * @return DSL 与版本
     */
    PipelineVersionDefinition getDefinition(Long pipelineId, Integer version);

    /**
     * 版本定义载体
     *
     * @param version    版本
     * @param definition DSL
     * @param locked     是否锁定
     */
    record PipelineVersionDefinition(Integer version, PipelineDefinition definition, boolean locked) {
    }
}
