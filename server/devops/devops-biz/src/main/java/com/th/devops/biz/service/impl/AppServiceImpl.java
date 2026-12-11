package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.jdbc.provider.Page;
import com.th.devops.api.dto.AppDTO;
import com.th.devops.api.dto.AppMemberDTO;
import com.th.devops.api.dto.RunStartDTO;
import com.th.devops.api.dto.query.AppQuery;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.AppMember;
import com.th.devops.api.entity.Artifact;
import com.th.devops.api.entity.Env;
import com.th.devops.api.entity.Pipeline;
import com.th.devops.api.entity.Project;
import com.th.devops.api.entity.Release;
import com.th.devops.api.entity.Repo;
import com.th.devops.api.entity.Run;
import com.th.devops.api.enums.AppStatusEnum;
import com.th.devops.api.enums.MemberRoleEnum;
import com.th.devops.api.vo.AppEnvStatusVO;
import com.th.devops.api.vo.AppMemberVO;
import com.th.devops.api.vo.AppOverviewVO;
import com.th.devops.api.vo.AppVO;
import com.th.devops.api.vo.ArtifactVO;
import com.th.devops.api.vo.ReleaseVO;
import com.th.devops.api.vo.RunVO;
import com.th.devops.biz.constant.DevopsError;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.AppMemberMapper;
import com.th.devops.biz.mapper.ArtifactMapper;
import com.th.devops.biz.mapper.EnvMapper;
import com.th.devops.biz.mapper.PipelineMapper;
import com.th.devops.biz.mapper.ProjectMapper;
import com.th.devops.biz.mapper.ReleaseMapper;
import com.th.devops.biz.mapper.RepoMapper;
import com.th.devops.biz.mapper.RunMapper;
import com.th.devops.biz.service.IAppService;
import com.th.devops.biz.service.IRunService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 应用服务实现
 */
@Service
@RequiredArgsConstructor
public class AppServiceImpl extends ServiceImpl<AppMapper, App> implements IAppService {

    private final AppMemberMapper appMemberMapper;
    private final ProjectMapper projectMapper;
    private final RepoMapper repoMapper;
    private final PipelineMapper pipelineMapper;
    private final RunMapper runMapper;
    private final ArtifactMapper artifactMapper;
    private final ReleaseMapper releaseMapper;
    private final EnvMapper envMapper;
    private final AppEnvMapper appEnvMapper;
    private final IRunService runService;

    @Override
    public IPage<AppVO> pageList(AppQuery body) {
        LambdaQueryWrapper<App> wrapper = Wrappers.<App>lambdaQuery()
                .eq(ObjUtil.isNotEmpty(body.getProjectId()), App::getProjectId, body.getProjectId())
                .like(StrUtil.isNotBlank(body.getCode()), App::getCode, body.getCode())
                .like(StrUtil.isNotBlank(body.getName()), App::getName, body.getName())
                .eq(ObjUtil.isNotEmpty(body.getStatus()), App::getStatus, body.getStatus())
                .eq(ObjUtil.isNotEmpty(body.getRepoId()), App::getRepoId, body.getRepoId())
                .orderByDesc(App::getCreateTime);
        IPage<App> page = page(Page.create(body), wrapper);
        IPage<AppVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        if (CollUtil.isEmpty(page.getRecords())) {
            result.setRecords(List.of());
            return result;
        }
        Map<Long, Project> projects = projectMapper.selectBatchIds(
                        page.getRecords().stream().map(App::getProjectId).distinct().toList())
                .stream().collect(Collectors.toMap(Project::getId, Function.identity()));
        List<Long> repoIds = page.getRecords().stream().map(App::getRepoId).filter(ObjUtil::isNotEmpty).distinct().toList();
        Map<Long, Repo> repos = repoIds.isEmpty() ? Collections.emptyMap()
                : repoMapper.selectBatchIds(repoIds).stream().collect(Collectors.toMap(Repo::getId, Function.identity()));
        result.setRecords(page.getRecords().stream().map(app -> toVO(app, projects, repos)).toList());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(AppDTO body) {
        App existing = ObjUtil.isEmpty(body.getId()) ? null : getById(body.getId());
        if (ObjUtil.isNotEmpty(body.getId()) && existing == null) {
            throw new ServiceException("应用不存在");
        }
        if (existing != null && !existing.getCode().equals(body.getCode())) {
            throw new ServiceException(DevopsError.CODE_CONFLICT, "应用编码保存后不可修改");
        }
        long count = count(Wrappers.<App>lambdaQuery().eq(App::getCode, body.getCode())
                .ne(ObjUtil.isNotEmpty(body.getId()), App::getId, body.getId()));
        if (count > 0) {
            throw new ServiceException(DevopsError.CODE_CONFLICT, "应用编码[" + body.getCode() + "]已存在");
        }
        if (projectMapper.selectById(body.getProjectId()) == null) {
            throw new ServiceException("归属项目不存在");
        }
        if (ObjUtil.isNotEmpty(body.getRepoId()) && repoMapper.selectById(body.getRepoId()) == null) {
            throw new ServiceException("代码源不存在");
        }
        App app = BeanUtil.copy(body, App.class);
        if (existing != null) {
            app.setWebhookCipher(existing.getWebhookCipher());
            app.setMainPipelineId(existing.getMainPipelineId());
            if (app.getStatus() == null) {
                app.setStatus(existing.getStatus());
            }
            if (StrUtil.isBlank(app.getDefaultBranch())) {
                app.setDefaultBranch(existing.getDefaultBranch());
            }
        } else {
            if (app.getStatus() == null) {
                app.setStatus(AppStatusEnum.ENABLED.getCode());
            }
            if (StrUtil.isBlank(app.getDefaultBranch())) {
                Repo repo = ObjUtil.isEmpty(app.getRepoId()) ? null : repoMapper.selectById(app.getRepoId());
                app.setDefaultBranch(repo != null && StrUtil.isNotBlank(repo.getDefaultBranch())
                        ? repo.getDefaultBranch() : "main");
            }
        }
        boolean isSuccess = saveOrUpdate(app);
        if (isSuccess && ObjUtil.isNotEmpty(app.getOwnerId())) {
            // 负责人自动成为应用成员，审批人候选与通知对象才能取到
            AppMember member = appMemberMapper.selectOne(Wrappers.<AppMember>lambdaQuery()
                    .eq(AppMember::getAppId, app.getId()).eq(AppMember::getUserId, app.getOwnerId()));
            if (member == null) {
                member = new AppMember();
                member.setAppId(app.getId());
                member.setUserId(app.getOwnerId());
                member.setRole(MemberRoleEnum.OWNER.getCode());
                appMemberMapper.insert(member);
            } else {
                member.setRole(MemberRoleEnum.OWNER.getCode());
                appMemberMapper.updateById(member);
            }
        }
        return isSuccess;
    }

    @Override
    public AppVO detail(Long id) {
        App app = requireApp(id);
        Map<Long, Project> projects = new java.util.HashMap<>();
        Project project = projectMapper.selectById(app.getProjectId());
        if (project != null) {
            projects.put(project.getId(), project);
        }
        Map<Long, Repo> repos = new java.util.HashMap<>();
        if (app.getRepoId() != null) {
            Repo repo = repoMapper.selectById(app.getRepoId());
            if (repo != null) {
                repos.put(repo.getId(), repo);
            }
        }
        return toVO(app, projects, repos);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的应用");
        }
        boolean isSuccess = removeByIds(ids);
        if (isSuccess) {
            appMemberMapper.delete(Wrappers.<AppMember>lambdaQuery().in(AppMember::getAppId, ids));
        }
        return isSuccess;
    }

    @Override
    public boolean archive(Long id) {
        App app = requireApp(id);
        app.setStatus(AppStatusEnum.ARCHIVED.getCode());
        return updateById(app);
    }

    @Override
    public Long trigger(RunStartDTO body) {
        App app = requireApp(body.getAppId());
        if (AppStatusEnum.ARCHIVED.getCode().equals(app.getStatus())) {
            throw new ServiceException(DevopsError.APP_ARCHIVED, "应用已归档，禁止触发");
        }
        if (AppStatusEnum.DISABLED.getCode().equals(app.getStatus())) {
            throw new ServiceException("应用已停用，禁止触发");
        }
        if (ObjUtil.isEmpty(body.getPipelineId())) {
            body.setPipelineId(app.getMainPipelineId());
        }
        if (ObjUtil.isEmpty(body.getPipelineId())) {
            throw new ServiceException("应用未设置主流水线，请选择流水线");
        }
        if (StrUtil.isBlank(body.getBranch())) {
            body.setBranch(app.getDefaultBranch());
        }
        return runService.start(body);
    }

    @Override
    public AppOverviewVO overview(Long id) {
        requireApp(id);
        AppOverviewVO overview = new AppOverviewVO();
        List<Run> runs = runMapper.selectList(Wrappers.<Run>lambdaQuery().eq(Run::getAppId, id)
                .orderByDesc(Run::getCreateTime).last("limit 10"));
        overview.setRecentRuns(runs.stream().map(this::toRunVO).toList());
        Artifact artifact = artifactMapper.selectOne(Wrappers.<Artifact>lambdaQuery().eq(Artifact::getAppId, id)
                .orderByDesc(Artifact::getCreateTime).last("limit 1"));
        if (artifact != null) {
            ArtifactVO artifactVO = BeanUtil.copy(artifact, ArtifactVO.class);
            overview.setLastArtifact(artifactVO);
        }
        Release release = releaseMapper.selectOne(Wrappers.<Release>lambdaQuery().eq(Release::getAppId, id)
                .orderByDesc(Release::getCreateTime).last("limit 1"));
        if (release != null) {
            overview.setLastRelease(BeanUtil.copy(release, ReleaseVO.class));
        }
        List<AppEnv> appEnvs = appEnvMapper.selectList(Wrappers.<AppEnv>lambdaQuery().eq(AppEnv::getAppId, id));
        if (CollUtil.isNotEmpty(appEnvs)) {
            Map<Long, Env> envMap = envMapper.selectBatchIds(appEnvs.stream().map(AppEnv::getEnvId).toList())
                    .stream().collect(Collectors.toMap(Env::getId, Function.identity()));
            overview.setEnvStatuses(appEnvs.stream().map(appEnv -> {
                AppEnvStatusVO status = new AppEnvStatusVO();
                status.setEnvId(appEnv.getEnvId());
                Env env = envMap.get(appEnv.getEnvId());
                if (env != null) {
                    status.setEnvCode(env.getCode());
                    status.setEnvName(env.getName());
                }
                Release latest = releaseMapper.selectOne(Wrappers.<Release>lambdaQuery()
                        .eq(Release::getAppId, id).eq(Release::getEnvId, appEnv.getEnvId())
                        .orderByDesc(Release::getCreateTime).last("limit 1"));
                if (latest != null) {
                    status.setReleaseId(latest.getId());
                    status.setStatus(latest.getStatus());
                    status.setDeployedAt(latest.getFinishedAt() != null ? latest.getFinishedAt() : latest.getCreateTime());
                }
                return status;
            }).toList());
        }
        return overview;
    }

    @Override
    public List<AppMemberVO> memberList(Long appId) {
        return appMemberMapper.selectList(Wrappers.<AppMember>lambdaQuery().eq(AppMember::getAppId, appId))
                .stream().map(item -> BeanUtil.copy(item, AppMemberVO.class)).toList();
    }

    @Override
    public boolean memberSave(AppMemberDTO body) {
        MemberRoleEnum role = MemberRoleEnum.of(body.getRole());
        if (role == null) {
            throw new ServiceException("成员角色不合法");
        }
        requireApp(body.getAppId());
        AppMember existing = appMemberMapper.selectOne(Wrappers.<AppMember>lambdaQuery()
                .eq(AppMember::getAppId, body.getAppId()).eq(AppMember::getUserId, body.getUserId()));
        if (existing != null) {
            existing.setRole(role.getCode());
            return appMemberMapper.updateById(existing) > 0;
        }
        AppMember member = new AppMember();
        member.setAppId(body.getAppId());
        member.setUserId(body.getUserId());
        member.setRole(role.getCode());
        return appMemberMapper.insert(member) > 0;
    }

    @Override
    public boolean memberDeleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的成员");
        }
        return appMemberMapper.deleteByIds(ids) > 0;
    }

    @Override
    public boolean setMainPipeline(Long appId, Long pipelineId) {
        App app = requireApp(appId);
        if (ObjUtil.isNotEmpty(pipelineId)) {
            Pipeline pipeline = pipelineMapper.selectById(pipelineId);
            if (pipeline == null || !appId.equals(pipeline.getAppId())) {
                throw new ServiceException("流水线不属于该应用");
            }
        }
        app.setMainPipelineId(pipelineId);
        return updateById(app);
    }

    @Override
    public App getByCode(String code) {
        return getOne(Wrappers.<App>lambdaQuery().eq(App::getCode, code));
    }

    private App requireApp(Long id) {
        App app = getById(id);
        if (app == null) {
            throw new ServiceException("应用不存在");
        }
        return app;
    }

    private AppVO toVO(App app, Map<Long, Project> projects, Map<Long, Repo> repos) {
        AppVO vo = BeanUtil.copy(app, AppVO.class);
        Project project = projects.get(app.getProjectId());
        if (project != null) {
            vo.setProjectName(project.getName());
        }
        Repo repo = repos.get(app.getRepoId());
        if (repo != null) {
            vo.setRepoName(repo.getName());
        }
        vo.setWebhookConfigured(StrUtil.isNotBlank(app.getWebhookCipher()));
        return vo;
    }

    private RunVO toRunVO(Run run) {
        RunVO vo = BeanUtil.copy(run, RunVO.class);
        App app = getById(run.getAppId());
        if (app != null) {
            vo.setAppCode(app.getCode());
            vo.setAppName(app.getName());
        }
        Pipeline pipeline = pipelineMapper.selectById(run.getPipelineId());
        if (pipeline != null) {
            vo.setPipelineCode(pipeline.getCode());
            vo.setPipelineName(pipeline.getName());
        }
        return vo;
    }
}
