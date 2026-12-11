package com.th.system.biz.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.th.system.api.entity.User;
import com.th.system.api.vo.UserImVO;
import com.th.system.api.vo.tree.MenuTree;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 根据租户id和用户账号查询用户信息
     *
     * <p>登录时还没有租户上下文，跳过租户拦截器，由入参显式限定租户。
     *
     * @param tenantId 租户id
     * @param account  用户账号
     * @return 用户信息
     */
    @InterceptorIgnore(tenantLine = "true")
    User selectByTenantIdAndUsername(@Param("tenantId") String tenantId, @Param("account") String account);

    /**
     * 根据用户id获取用户权限菜单列表
     *
     * <p>登录时无租户上下文，跳过租户拦截器由入参限定，否则超管分支会查出其它租户的菜单。
     *
     * @param id       用户id
     * @param isSuper  是否超管 0=否 1=是
     * @param tenantId 租户id
     * @return 权限菜单列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MenuTree> selectPermissionsById(@Param("tenantId") String tenantId, @Param("id") Long id, @Param("isSuper") Integer isSuper);

    /**
     * 按用户id批量查询 IM 标识（内部接口无会话，跳过租户拦截器）
     *
     * @param ids 用户id列表
     * @return 用户 IM 标识
     */
    @InterceptorIgnore(tenantLine = "true")
    List<UserImVO> selectImUsersByIds(@Param("ids") List<Long> ids);

    /**
     * 按角色id查询用户id列表（内部接口无会话，跳过租户拦截器）
     *
     * @param roleIds 角色id列表
     * @return 用户id列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectUserIdsByRoles(@Param("roleIds") List<Long> roleIds);
}
