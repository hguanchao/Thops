package com.th.system.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.AuthException;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.http.HttpStatus;
import com.th.common.core.utils.CollUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.security.utils.AuthUtil;
import com.th.system.api.dto.RoleAuthorize;
import com.th.system.api.entity.RoleDept;
import com.th.system.biz.mapper.RoleDeptMapper;
import com.th.system.biz.service.IRoleDeptService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class RoleDeptServiceImpl extends ServiceImpl<RoleDeptMapper, RoleDept> implements IRoleDeptService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean authorizeDept(RoleAuthorize<Long, Long> body) {
        if (!AuthUtil.isSuper()) {
            throw new AuthException(HttpStatus.FORBIDDEN);
        }
        List<Long> roleIds = body.getAuthorizedIds();
        List<Long> deptIds = body.getAuthorizeIds();
        if (CollUtil.isEmpty(roleIds)) {
            throw new ServiceException("请选择要授权的角色");
        }
        // 先清空再按新集合重建，空部门集合表示撤销该角色的全部部门授权
        remove(Wrappers.<RoleDept>lambdaQuery().in(RoleDept::getRoleId, roleIds));
        if (CollUtil.isEmpty(deptIds)) {
            return true;
        }
        List<RoleDept> roleDeptList = new ArrayList<>();
        deptIds.forEach(deptId -> roleIds.forEach(roleId -> roleDeptList.add(new RoleDept(roleId, deptId))));
        return saveBatch(roleDeptList);
    }
}
