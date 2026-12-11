package com.th.system.biz.wrapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.constant.IntConst;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.BaseEntityWrapper;
import com.th.common.security.utils.AuthUtil;
import com.th.system.api.dto.query.UserQuery;
import com.th.system.api.entity.User;
import com.th.system.api.vo.UserVO;

public class UserWrapper extends BaseEntityWrapper<User, UserVO> {

    public static UserWrapper build() {
        return new UserWrapper();
    }

    @Override
    public UserVO vo(User entity) {
        return BeanUtil.copy(entity, UserVO.class);
    }

    public LambdaQueryWrapper<User> lambda(UserQuery query) {
        LambdaQueryWrapper<User> queryWrapper = Wrappers.<User>lambdaQuery();
        String tenantId = query.getTenantId();
        queryWrapper.eq(StrUtil.isNotBlank(tenantId), User::getTenantId, tenantId);
        // 按 id 批量取姓名时使用，供服务间调用
        queryWrapper.in(CollUtil.isNotEmpty(query.getIds()), User::getId, query.getIds());
        String keyword = query.getKeyword();
        queryWrapper.and(StrUtil.isNotBlank(keyword),
                item -> item.like(User::getNickname, keyword).or().like(User::getAccount, keyword));
        String account = query.getAccount();
        queryWrapper.like(StrUtil.isNotBlank(account), User::getAccount, account);
        String nickname = query.getNickname();
        queryWrapper.like(StrUtil.isNotBlank(nickname), User::getNickname, nickname);
        Integer status = query.getStatus();
        queryWrapper.eq(ObjUtil.isNotEmpty(status), User::getStatus, status);
        String deptId = query.getDeptId();
        queryWrapper.like(StrUtil.isNotBlank(deptId), User::getDeptId, deptId);
        Long currentUserId = AuthUtil.getUserId();
        if (currentUserId != null) {
            // 用户管理列表不展示超管与当前登录人；内部调用没有会话，不做这两个排除
            queryWrapper.eq(User::getIsSuper, IntConst.ZERO);
            queryWrapper.ne(User::getId, currentUserId);
        }
        queryWrapper.orderByDesc(CollUtil.asList(User::getIsSuper, User::getStatus, User::getCreateTime));
        return queryWrapper;
    }
}
