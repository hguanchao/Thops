package com.th.system.biz.service;

import com.th.common.jdbc.base.IService;
import com.th.system.api.dto.RoleAuthorize;
import com.th.system.api.entity.RoleDept;

public interface IRoleDeptService extends IService<RoleDept> {

    /**
     * 角色授权部门
     *
     * @param body 参数体
     * @return 是否成功
     */
    boolean authorizeDept(RoleAuthorize<Long, Long> body);
}
