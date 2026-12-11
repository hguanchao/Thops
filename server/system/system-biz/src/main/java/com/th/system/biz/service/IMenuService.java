package com.th.system.biz.service;

import com.th.common.jdbc.base.IService;
import com.th.system.api.dto.MenuDTO;
import com.th.system.api.dto.query.MenuQuery;
import com.th.system.api.entity.Menu;
import com.th.system.api.vo.tree.MenuTree;

import java.util.List;

public interface IMenuService extends IService<Menu> {

    /**
     * 菜单管理-树形列表
     *
     * @param body 查询条件
     * @return 树形列表
     */
    List<MenuTree> treeList(MenuQuery body);

    /**
     * 菜单管理-编辑信息
     *
     * @param body 表单数据
     * @return 是否成功
     */
    boolean save(MenuDTO body);

    /**
     * 菜单管理-删除信息
     *
     * @param ids 菜单id，支持批量
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);
}
