package com.th.system.biz.service;

import com.th.common.jdbc.base.IService;
import com.th.system.api.dto.RoleAuthorize;
import com.th.system.api.entity.Role;
import com.th.system.api.entity.UserRole;

import java.util.List;

public interface IUserRoleService extends IService<UserRole> {

    /**
     * 角色列表
     *
     * @param roleIds 角色id集合
     * @return 角色列表
     */
    List<Role> roles(List<Long> roleIds);

    /**
     * 用户角色列表
     *
     * @param userIds 用户id集合
     * @return 角色列表
     */
    List<Role> userRoles(List<Long> userIds);

    /**
     * 用户授权角色
     *
     * @param body 参数体
     * @return 是否成功
     */
    boolean authorizeRole(RoleAuthorize<Long, Long> body);
}
