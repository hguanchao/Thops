package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.jdbc.base.IService;
import com.th.devops.api.dto.DeployTargetDTO;
import com.th.devops.api.dto.query.DeployTargetQuery;
import com.th.devops.api.entity.DeployTarget;
import com.th.devops.api.vo.ConnectTestVO;
import com.th.devops.api.vo.DeployTargetVO;

import java.util.List;
import java.util.Map;

/**
 * 部署目标服务
 */
public interface IDeployTargetService extends IService<DeployTarget> {

    /**
     * 分页
     *
     * @param body 查询
     * @return 分页
     */
    IPage<DeployTargetVO> pageList(DeployTargetQuery body);

    /**
     * 保存
     *
     * @param body 表单
     * @return 是否成功
     */
    boolean save(DeployTargetDTO body);

    /**
     * 详情
     *
     * @param id 目标id
     * @return 详情
     */
    DeployTargetVO detail(Long id);

    /**
     * 删除
     *
     * @param ids 目标id
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);

    /**
     * 连接测试
     *
     * @param id 目标id
     * @return 结果
     */
    ConnectTestVO test(Long id);

    /**
     * 解密配置，仅内部使用
     *
     * @param target 目标
     * @return 配置
     */
    Map<String, Object> decryptConfig(DeployTarget target);
}
