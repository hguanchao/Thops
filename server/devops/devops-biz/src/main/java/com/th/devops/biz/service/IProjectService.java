package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.jdbc.base.IService;
import com.th.devops.api.dto.ProjectDTO;
import com.th.devops.api.dto.query.ProjectQuery;
import com.th.devops.api.entity.Project;
import com.th.devops.api.vo.ProjectVO;

import java.util.List;

/**
 * 项目服务
 */
public interface IProjectService extends IService<Project> {

    IPage<ProjectVO> pageList(ProjectQuery body);

    List<ProjectVO> listAll();

    boolean save(ProjectDTO body);

    boolean deleted(List<Long> ids);
}
