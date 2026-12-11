package com.th.system.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.jdbc.base.IService;
import com.th.system.api.dto.DeptDTO;
import com.th.system.api.dto.query.DeptQuery;
import com.th.system.api.entity.Dept;
import com.th.system.api.vo.tree.DeptTree;

import java.util.List;

public interface IDeptService extends IService<Dept> {

    /**
     * 部门管理-分页列表
     *
     * @param body 查询条件
     * @return 分页列表
     */
    IPage<DeptTree> pageList(DeptQuery body);

    /**
     * 部门管理-树结构列表
     *
     * @param body 查询条件
     * @return 树结构列表
     */
    List<DeptTree> treeList(DeptQuery body);

    /**
     * 部门管理-详情信息
     *
     * @param id 部门id
     * @return 详情信息
     */
    DeptTree detail(Long id);

    /**
     * 部门管理-编辑信息
     *
     * @param body 表单数据
     * @return 是否成功
     */
    boolean save(DeptDTO body);

    /**
     * 部门管理-删除信息
     *
     * @param ids 部门id，支持批量
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);

    /**
     * 查询部门及各自全部下级部门id，单个部门传单元素集合即可
     *
     * @param deptIds 部门id集合
     * @return 部门id集合，入参为空时返回空集合
     */
    List<Long> selfAndChildIds(List<Long> deptIds);
}
