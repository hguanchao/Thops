package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.jdbc.base.IService;
import com.th.devops.api.dto.AppEnvDTO;
import com.th.devops.api.dto.query.AppEnvQuery;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.vo.AppEnvVO;

import java.util.List;

/**
 * 应用-环境绑定服务
 */
public interface IAppEnvService extends IService<AppEnv> {

    /**
     * 分页
     *
     * @param body 查询
     * @return 分页
     */
    IPage<AppEnvVO> pageList(AppEnvQuery body);

    /**
     * 保存
     *
     * @param body 表单
     * @return 是否成功
     */
    boolean save(AppEnvDTO body);

    /**
     * 删除
     *
     * @param ids 绑定id
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);

    /**
     * 取应用环境绑定
     *
     * @param appId 应用id
     * @param envId 环境id
     * @return 绑定
     */
    AppEnv getByAppEnv(Long appId, Long envId);
}
