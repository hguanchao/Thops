package com.th.system.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.constant.IntConst;
import com.th.common.core.constant.StrConst;
import com.th.common.core.constant.SysConst;
import com.th.common.core.enums.GenderEnum;
import com.th.common.core.exception.AuthException;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.http.HttpStatus;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.CryptoUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.jdbc.provider.Page;
import com.th.common.security.utils.AuthUtil;
import com.th.system.api.dto.RoleAuthorize;
import com.th.system.api.dto.UserDTO;
import com.th.system.api.dto.query.UserQuery;
import com.th.system.api.entity.User;
import com.th.system.api.entity.UserRole;
import com.th.system.api.enums.EnableStatusEnum;
import com.th.system.api.vo.UserVO;
import com.th.system.api.vo.tree.MenuTree;
import com.th.system.biz.mapper.UserMapper;
import com.th.system.biz.service.IUserRoleService;
import com.th.system.biz.service.IUserService;
import com.th.system.biz.wrapper.UserWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {
    private final IUserRoleService userRoleService;

    @Override
    public User auth(String tenantId, String account) {
        return baseMapper.selectByTenantIdAndUsername(tenantId, account);
    }

    @Override
    public IPage<UserVO> pageList(UserQuery body) {
        UserWrapper wrapper = UserWrapper.build();
        IPage<UserVO> pages = wrapper.pageVo(page(Page.create(body), wrapper.lambda(body)));
        if (CollUtil.isNotEmpty(pages.getRecords())) {
            List<Long> userIds = pages.getRecords().stream().map(UserVO::getId).collect(Collectors.toList());
            Map<Long, List<Long>> userRoleMap = userRoleService.list(Wrappers.<UserRole>lambdaQuery().in(UserRole::getUserId, userIds))
                    .stream().collect(Collectors.groupingBy(UserRole::getUserId, Collectors.mapping(UserRole::getRoleId, Collectors.toList())));
            for (UserVO record : pages.getRecords()) {
                List<Long> roleIds = userRoleMap.get(record.getId());
                if (CollUtil.isNotEmpty(roleIds)) {
                    record.setRoleId(StrUtil.join(roleIds));
                }
            }
        }
        return pages;
    }

    @Override
    public UserVO detail(Long id) {
        User user = getById(id);
        if (ObjUtil.isEmpty(user)) {
            throw new ServiceException("用户不存在");
        }
        UserVO vo = BeanUtil.copy(user, UserVO.class);
        List<Long> roleIds = userRoleService.list(Wrappers.<UserRole>lambdaQuery()
                .eq(UserRole::getUserId, id), UserRole::getRoleId);
        vo.setRoleId(StrUtil.join(roleIds, StrConst.COMMA));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(UserDTO body) {
        User user = BeanUtil.copy(body, User.class);
        long count = count(Wrappers.<User>lambdaQuery().eq(User::getAccount, user.getAccount())
                .ne(ObjUtil.isNotEmpty(user.getId()), User::getId, user.getId()));
        if (count > IntConst.ZERO) {
            throw new ServiceException("账号[" + user.getAccount() + "]已存在");
        }
        if (ObjUtil.isEmpty(user.getId())) {
            user.setAvatar(GenderEnum.getAvatar(user.getGender()));
            user.setPassword(CryptoUtil.bcryptEncode(SysConst.DEFAULT_PASSWORD));
        } else if (StrUtil.isNotBlank(body.getPassword())) {
            user.setPassword(CryptoUtil.bcryptEncode(body.getPassword()));
        } else {
            user.setPassword(null);
        }
        boolean isCreate = ObjUtil.isEmpty(body.getId());
        boolean isSuccess = saveOrUpdate(user);
        if (isSuccess) {
            String roleId = body.getRoleId();
            if (StrUtil.isNotBlank(roleId)) {
                RoleAuthorize<Long, Long> roleAuthorize = new RoleAuthorize<>(
                        CollUtil.toLongList(roleId), CollUtil.asList(user.getId())
                );
                userRoleService.authorizeRole(roleAuthorize);
            }
            // 改密或禁用后注销旧令牌，防止账号凭既有会话继续访问
            boolean revokeRequired = StrUtil.isNotBlank(body.getPassword())
                    || EnableStatusEnum.DISABLED.is(user.getStatus());
            if (!isCreate && revokeRequired) {
                AuthUtil.revokeAll(user.getId());
            }
        }
        return isSuccess;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean resetPassword(Long id) {
        // 重置密码等同于接管账号，仅超管可执行
        if (!AuthUtil.isSuper()) {
            throw new AuthException(HttpStatus.FORBIDDEN);
        }
        if (ObjUtil.isEmpty(getById(id))) {
            throw new ServiceException("用户不存在");
        }
        String password = CryptoUtil.bcryptEncode(SysConst.DEFAULT_PASSWORD);
        boolean isSuccess = update(Wrappers.<User>lambdaUpdate().set(User::getPassword, password).eq(User::getId, id));
        if (isSuccess) {
            // 重置密码等同于接管账号，注销旧令牌使旧会话失效
            AuthUtil.revokeAll(id);
        }
        return isSuccess;
    }

    @Override
    public List<MenuTree> permissions(String tenantId, Long id, Integer isSuper) {
        return baseMapper.selectPermissionsById(tenantId, id, isSuper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean changePassword(String oldPassword, String newPassword) {
        Long userId = AuthUtil.getUserId();
        User user = getById(userId);
        if (ObjUtil.isEmpty(user)) {
            throw new ServiceException("用户不存在");
        }
        if (!CryptoUtil.bcryptMatches(oldPassword, user.getPassword())) {
            throw new ServiceException("当前密码不正确");
        }
        if (ObjUtil.equals(oldPassword, newPassword)) {
            throw new ServiceException("新密码不能与当前密码相同");
        }
        String encoded = CryptoUtil.bcryptEncode(newPassword);
        boolean isSuccess = update(Wrappers.<User>lambdaUpdate()
                .set(User::getPassword, encoded).eq(User::getId, userId));
        if (isSuccess) {
            // 改密后注销旧令牌，要求重新登录
            AuthUtil.revokeAll(userId);
        }
        return isSuccess;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的用户");
        }
        boolean isSuccess = removeByIds(ids);
        if (isSuccess) {
            // 删除后注销令牌，防止被删账号凭旧会话访问系统
            ids.forEach(AuthUtil::revokeAll);
            userRoleService.remove(Wrappers.<UserRole>lambdaQuery().in(UserRole::getUserId, ids));
        }
        return isSuccess;
    }

    @Override
    public boolean authorizeRole(RoleAuthorize<Long, Long> body) {
        return userRoleService.authorizeRole(body);
    }
}
