package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.jdbc.base.IService;
import com.th.devops.api.dto.EnvVariableDTO;
import com.th.devops.api.dto.query.EnvVariableQuery;
import com.th.devops.api.entity.EnvVariable;
import com.th.devops.api.vo.EnvVariableVO;

import java.util.List;

/**
 * 环境变量服务
 */
public interface IEnvVariableService extends IService<EnvVariable> {

    /**
     * 分页
     *
     * @param body 查询
     * @return 分页
     */
    IPage<EnvVariableVO> pageList(EnvVariableQuery body);

    /**
     * 保存
     *
     * @param body 表单
     * @return 是否成功
     */
    boolean save(EnvVariableDTO body);

    /**
     * 删除
     *
     * @param ids 变量id
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);

    /**
     * 取环境变量实体，供运行解析
     *
     * @param envId 环境id
     * @return 变量
     */
    List<EnvVariable> listForRun(Long envId);
}
