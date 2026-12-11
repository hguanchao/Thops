package com.th.system.biz.wrapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.BaseEntityWrapper;
import com.th.system.api.dto.query.MenuQuery;
import com.th.system.api.entity.Menu;
import com.th.system.api.vo.tree.MenuTree;

public class MenuWrapper extends BaseEntityWrapper<Menu, MenuTree> {
    public static MenuWrapper build() {
        return new MenuWrapper();
    }

    @Override
    public MenuTree vo(Menu entity) {
        return BeanUtil.copy(entity, MenuTree.class);
    }

    public LambdaQueryWrapper<Menu> lambda(MenuQuery query) {
        String tenantId = query.getTenantId();
        String name = query.getName();
        Integer type = query.getType();
        Integer status = query.getStatus();
        return Wrappers.<Menu>lambdaQuery()
                .eq(StrUtil.isNotBlank(tenantId), Menu::getTenantId, tenantId)
                .like(StrUtil.isNotBlank(name), Menu::getName, name)
                .eq(ObjUtil.isNotEmpty(type), Menu::getType, type)
                .eq(ObjUtil.isNotEmpty(status), Menu::getStatus, status)
                .orderByAsc(Menu::getSort).orderByDesc(Menu::getCreateTime);
    }
}
