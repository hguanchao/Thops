package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.jdbc.provider.Page;
import com.th.devops.api.dto.ProjectDTO;
import com.th.devops.api.dto.query.ProjectQuery;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.Project;
import com.th.devops.api.vo.ProjectVO;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.ProjectMapper;
import com.th.devops.biz.service.IProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 项目服务实现
 */
@Service
@RequiredArgsConstructor
public class ProjectServiceImpl extends ServiceImpl<ProjectMapper, Project> implements IProjectService {

    private final AppMapper appMapper;

    @Override
    public IPage<ProjectVO> pageList(ProjectQuery body) {
        IPage<Project> page = page(Page.create(body), Wrappers.<Project>lambdaQuery()
                .like(StrUtil.isNotBlank(body.getCode()), Project::getCode, body.getCode())
                .like(StrUtil.isNotBlank(body.getName()), Project::getName, body.getName())
                .orderByAsc(Project::getCreateTime));
        IPage<ProjectVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(BeanUtil.copy(page.getRecords(), ProjectVO.class));
        return result;
    }

    @Override
    public List<ProjectVO> listAll() {
        return BeanUtil.copy(list(Wrappers.<Project>lambdaQuery().orderByAsc(Project::getCreateTime)),
                ProjectVO.class);
    }

    @Override
    public boolean save(ProjectDTO body) {
        long count = count(Wrappers.<Project>lambdaQuery().eq(Project::getCode, body.getCode())
                .ne(ObjUtil.isNotEmpty(body.getId()), Project::getId, body.getId()));
        if (count > 0) {
            throw new ServiceException("项目编码[" + body.getCode() + "]已存在");
        }
        Project project = BeanUtil.copy(body, Project.class);
        if (project.getMaxConcurrency() == null) {
            project.setMaxConcurrency(5);
        }
        if (project.getMaxArtifactMb() == null) {
            project.setMaxArtifactMb(1024);
        }
        return saveOrUpdate(project);
    }

    @Override
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的项目");
        }
        long count = appMapper.selectCount(Wrappers.<App>lambdaQuery().in(App::getProjectId, ids));
        if (count > 0) {
            throw new ServiceException("项目下存在应用，请先处理应用");
        }
        return removeByIds(ids);
    }
}
