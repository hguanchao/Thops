package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.jdbc.base.IService;
import com.th.devops.api.dto.EnvDTO;
import com.th.devops.api.dto.query.EnvQuery;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.vo.EnvVO;

import java.util.List;

/**
 * 应用环境服务
 */
public interface IEnvService extends IService<AppEnv> {

    /**
     * 分页
     *
     * @param body 查询
     * @return 分页
     */
    IPage<EnvVO> pageList(EnvQuery body);

    /**
     * 全部环境
     *
     * @param appId 应用id，空表示全部
     * @return 环境
     */
    List<EnvVO> listAll(Long appId);

    /**
     * 保存
     *
     * @param body 表单
     * @return 是否成功
     */
    boolean save(EnvDTO body);

    /**
     * 详情
     *
     * @param id 环境id
     * @return 详情
     */
    EnvVO detail(Long id);

    /**
     * 删除
     *
     * @param ids 环境id
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);
}
