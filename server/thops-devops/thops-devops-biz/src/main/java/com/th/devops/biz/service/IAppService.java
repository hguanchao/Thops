package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.jdbc.base.IService;
import com.th.devops.api.dto.AppDTO;
import com.th.devops.api.dto.AppMemberDTO;
import com.th.devops.api.dto.RunStartDTO;
import com.th.devops.api.dto.query.AppQuery;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.AppMember;
import com.th.devops.api.vo.AppMemberVO;
import com.th.devops.api.vo.AppOverviewVO;
import com.th.devops.api.vo.AppVO;

import java.util.List;

/**
 * 应用服务
 */
public interface IAppService extends IService<App> {

    /**
     * 分页列表
     *
     * @param body 查询
     * @return 分页
     */
    IPage<AppVO> pageList(AppQuery body);

    /**
     * 保存
     *
     * @param body 表单
     * @return 是否成功
     */
    boolean save(AppDTO body);

    /**
     * 详情
     *
     * @param id 应用id
     * @return 详情
     */
    AppVO detail(Long id);

    /**
     * 删除
     *
     * @param ids 应用id
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);

    /**
     * 归档
     *
     * @param id 应用id
     * @return 是否成功
     */
    boolean archive(Long id);

    /**
     * 手动触发构建
     *
     * @param body 触发参数
     * @return 运行id
     */
    Long trigger(RunStartDTO body);

    /**
     * 运行态概览
     *
     * @param id 应用id
     * @return 概览
     */
    AppOverviewVO overview(Long id);

    /**
     * 成员列表
     *
     * @param appId 应用id
     * @return 成员
     */
    List<AppMemberVO> memberList(Long appId);

    /**
     * 保存成员
     *
     * @param body 成员
     * @return 是否成功
     */
    boolean memberSave(AppMemberDTO body);

    /**
     * 删除成员
     *
     * @param ids 成员id
     * @return 是否成功
     */
    boolean memberDeleted(List<Long> ids);

    /**
     * 设置主流水线
     *
     * @param appId      应用id
     * @param pipelineId 流水线id
     * @return 是否成功
     */
    boolean setMainPipeline(Long appId, Long pipelineId);

    /**
     * 按编码取应用
     *
     * @param code 编码
     * @return 应用
     */
    App getByCode(String code);
}
