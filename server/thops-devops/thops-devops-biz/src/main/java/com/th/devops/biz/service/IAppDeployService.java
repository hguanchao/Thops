package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.jdbc.base.IService;
import com.th.devops.api.dto.AppDeployDTO;
import com.th.devops.api.dto.query.AppDeployQuery;
import com.th.devops.api.entity.AppDeploy;
import com.th.devops.api.vo.AppDeployVO;
import com.th.devops.api.vo.ConnectTestVO;

import java.util.List;
import java.util.Map;

/**
 * 应用部署服务
 */
public interface IAppDeployService extends IService<AppDeploy> {

    /**
     * 分页
     *
     * @param body 查询
     * @return 分页
     */
    IPage<AppDeployVO> pageList(AppDeployQuery body);

    /**
     * 保存
     *
     * @param body 表单
     * @return 是否成功
     */
    boolean save(AppDeployDTO body);

    /**
     * 详情
     *
     * @param id 部署id
     * @return 详情
     */
    AppDeployVO detail(Long id);

    /**
     * 删除
     *
     * @param ids 部署id
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);

    /**
     * 连接测试
     *
     * @param id 部署id
     * @return 结果
     */
    ConnectTestVO test(Long id);

    /**
     * 应用环境下全部部署，按创建时间排序
     *
     * @param appId 应用id
     * @param envId 应用环境id
     * @return 部署
     */
    List<AppDeploy> listByAppEnv(Long appId, Long envId);

    /**
     * 拼装执行器使用的部署配置
     *
     * @param deploy 部署
     * @return 配置
     */
    Map<String, Object> targetConfig(AppDeploy deploy);
}
