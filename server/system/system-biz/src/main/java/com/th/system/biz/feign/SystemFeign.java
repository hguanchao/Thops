package com.th.system.biz.feign;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.NumUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.core.utils.TreeUtil;
import com.th.common.security.model.AuthPerm;
import com.th.common.security.model.AuthUser;
import com.th.system.api.entity.Role;
import com.th.system.api.entity.RoleDept;
import com.th.system.api.entity.User;
import com.th.system.api.enums.DataScopeEnum;
import com.th.system.api.feign.ISystemFeign;
import com.th.system.api.vo.UserImVO;
import com.th.system.api.vo.tree.MenuTree;
import com.th.system.biz.mapper.UserMapper;
import com.th.system.biz.service.IDeptService;
import com.th.system.biz.service.IRoleDeptService;
import com.th.system.biz.service.IUserRoleService;
import com.th.system.biz.service.IUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 系统服务契约的服务端实现
 *
 * <p>内部接口没有用户会话：租户由查询条件显式限定，并跳过租户拦截器，
 * 否则会被拼上 tenant_id = '' 查不到数据。
 */
@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
public class SystemFeign implements ISystemFeign {

    private final IUserService userService;
    private final UserMapper userMapper;
    private final IDeptService deptService;
    private final IUserRoleService userRoleService;
    private final IRoleDeptService roleDeptService;

    @Override
    public AuthUser userAuth(String tenantId, String account) {
        User user = userService.auth(tenantId, account);
        if (user == null) {
            return null;
        }
        AuthUser authUser = BeanUtil.copy(user, AuthUser.class);
        List<Role> userRoles = userRoleService.userRoles(CollUtil.asList(user.getId()));
        authUser.setRoleId(userRoles.stream().map(item -> StrUtil.toStr(item.getId())).collect(Collectors.joining(",")));
        List<MenuTree> permissions = userService.permissions(user.getTenantId(), user.getId(), user.getIsSuper());
        // 权限查询返回平铺列表，登录后需组树下发，前端依赖 children 渲染多级菜单
        authUser.setPermissions(TreeUtil.build(BeanUtil.copy(permissions, AuthPerm.class)));
        fillDataScope(authUser, NumUtil.toLong(user.getDeptId()), userRoles);
        return authUser;
    }

    @Override
    public List<UserImVO> listImUsers(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return List.of();
        }
        return userMapper.selectImUsersByIds(ids);
    }

    @Override
    public List<Long> listUserIdsByRoles(List<Long> roleIds) {
        if (CollUtil.isEmpty(roleIds)) {
            return List.of();
        }
        return userMapper.selectUserIdsByRoles(roleIds);
    }

    /**
     * 计算数据可见范围
     *
     * <p>登录时算一次随会话缓存，SQL 拦截器直接读快照，不在每次查询时回表。
     * 多角色取并集，任一角色可看全部即为全部。
     *
     * @param authUser 认证用户
     * @param deptId   部门id
     * @param roles    用户角色列表
     */
    private void fillDataScope(AuthUser authUser, Long deptId, List<Role> roles) {
        Set<Long> deptIds = new HashSet<>();
        Set<Long> customDeptIds = new HashSet<>();
        boolean self = false;
        for (Role role : roles) {
            DataScopeEnum scope = DataScopeEnum.of(role.getDataScope());
            if (scope == null) {
                continue;
            }
            switch (scope) {
                // 可看全部时其余角色不必再算，直接定稿返回
                case ALL -> {
                    authUser.setDataAll(true);
                    authUser.setDataSelf(false);
                    authUser.setDataDeptIds(Set.of());
                    return;
                }
                case CUSTOM -> customDeptIds.addAll(roleDeptService.listObjs(Wrappers.<RoleDept>lambdaQuery()
                        .select(RoleDept::getDeptId).eq(RoleDept::getRoleId, role.getId())));
                case DEPT -> Optional.ofNullable(deptId).ifPresent(deptIds::add);
                case DEPT_AND_CHILD -> Optional.ofNullable(deptId)
                        .ifPresent(id -> deptIds.addAll(deptService.selfAndChildIds(List.of(id))));
                case SELF -> self = true;
            }
        }
        if (!customDeptIds.isEmpty()) {
            deptIds.addAll(deptService.selfAndChildIds(List.copyOf(customDeptIds)));
        }
        authUser.setDataAll(false);
        authUser.setDataSelf(self);
        authUser.setDataDeptIds(deptIds);
    }
}
