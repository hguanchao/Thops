package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.devops.api.dto.ArtifactCallbackDTO;
import com.th.devops.api.dto.query.ArtifactQuery;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.Artifact;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.Project;
import com.th.devops.api.entity.Release;
import com.th.devops.api.entity.Run;
import com.th.devops.api.enums.EnvTypeEnum;
import com.th.devops.api.enums.ReleaseStatusEnum;
import com.th.devops.api.vo.ArtifactDetailVO;
import com.th.devops.api.vo.ArtifactVO;
import com.th.devops.api.vo.ReleaseVO;
import com.th.devops.api.vo.RunVO;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.constant.DevopsError;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.ArtifactMapper;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.ProjectMapper;
import com.th.devops.biz.mapper.ReleaseMapper;
import com.th.devops.biz.mapper.RunMapper;
import com.th.devops.biz.service.IArtifactService;
import com.th.devops.biz.util.CallbackTimeUtil;
import com.th.devops.biz.util.TagGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 制品服务实现
 */
@Service
@RequiredArgsConstructor
public class ArtifactServiceImpl implements IArtifactService {

    private final ArtifactMapper artifactMapper;
    private final RunMapper runMapper;
    private final AppMapper appMapper;
    private final ProjectMapper projectMapper;
    private final ReleaseMapper releaseMapper;
    private final AppEnvMapper appEnvMapper;
    private final AuditService auditService;
    private final DevopsProperties properties;

    @Override
    public IPage<ArtifactVO> pageList(ArtifactQuery body) {
        IPage<Artifact> page = artifactMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(body.getCurrent(), body.getSize()),
                Wrappers.<Artifact>lambdaQuery()
                        .eq(ObjUtil.isNotEmpty(body.getAppId()), Artifact::getAppId, body.getAppId())
                        .eq(StrUtil.isNotBlank(body.getBranch()), Artifact::getBranch, body.getBranch())
                        .eq(ObjUtil.isNotEmpty(body.getPromoted()), Artifact::getPromoted, body.getPromoted())
                        .ge(StrUtil.isNotBlank(body.getStartTime()), Artifact::getCreateTime,
                                CallbackTimeUtil.parse(body.getStartTime()))
                        .le(StrUtil.isNotBlank(body.getEndTime()), Artifact::getCreateTime,
                                CallbackTimeUtil.parse(body.getEndTime()))
                        .orderByDesc(Artifact::getCreateTime));
        IPage<ArtifactVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        if (CollUtil.isEmpty(page.getRecords())) {
            result.setRecords(List.of());
            return result;
        }
        Map<Long, App> apps = appMapper.selectBatchIds(page.getRecords().stream()
                        .map(Artifact::getAppId).distinct().toList())
                .stream().collect(Collectors.toMap(App::getId, Function.identity()));
        result.setRecords(page.getRecords().stream().map(item -> toVO(item, apps)).toList());
        return result;
    }

    @Override
    public ArtifactDetailVO detail(Long id) {
        Artifact artifact = artifactMapper.selectById(id);
        if (artifact == null) {
            throw new ServiceException("制品不存在");
        }
        ArtifactDetailVO vo = BeanUtil.copy(artifact, ArtifactDetailVO.class);
        App app = appMapper.selectById(artifact.getAppId());
        if (app != null) {
            vo.setAppCode(app.getCode());
            vo.setAppName(app.getName());
        }
        if (artifact.getRunId() != null) {
            Run run = runMapper.selectById(artifact.getRunId());
            if (run != null) {
                vo.setSourceRun(BeanUtil.copy(run, RunVO.class));
            }
        }
        List<Release> releases = releaseMapper.selectList(Wrappers.<Release>lambdaQuery()
                .eq(Release::getArtifactId, id).orderByDesc(Release::getCreateTime));
        vo.setReleases(releases.stream().map(item -> {
            ReleaseVO releaseVO = BeanUtil.copy(item, ReleaseVO.class);
            AppEnv env = appEnvMapper.selectById(item.getEnvId());
            if (env != null) {
                releaseVO.setEnvCode(env.getCode());
                releaseVO.setEnvName(env.getName());
            }
            return releaseVO;
        }).toList());
        return vo;
    }

    @Override
    public Long register(ArtifactCallbackDTO body) {
        if (StrUtil.isBlank(body.getDigest())) {
            throw new ServiceException("制品 digest 不能为空");
        }
        if (StrUtil.isBlank(body.getImage())) {
            throw new ServiceException("制品 image 不能为空");
        }
        Run run = body.getRunId() == null ? null : runMapper.selectById(body.getRunId());
        if (run == null) {
            throw new ServiceException("制品来源运行不存在");
        }
        App app = appMapper.selectById(run.getAppId());
        if (app == null) {
            throw new ServiceException("制品所属应用不存在");
        }
        Project project = projectMapper.selectById(app.getProjectId());
        if (project != null && project.getMaxArtifactMb() != null && body.getSize() != null
                && body.getSize() > project.getMaxArtifactMb() * 1024L * 1024L) {
            throw new ServiceException("制品大小超过项目上限 " + project.getMaxArtifactMb() + "MB");
        }
        Artifact existing = artifactMapper.selectOne(Wrappers.<Artifact>lambdaQuery()
                .eq(Artifact::getRunId, run.getId()).last("limit 1"));
        Artifact artifact = existing == null ? new Artifact() : existing;
        artifact.setAppId(run.getAppId());
        artifact.setRunId(run.getId());
        artifact.setRegistry(body.getRegistry());
        artifact.setImage(body.getImage());
        artifact.setTag(StrUtil.isBlank(body.getTag())
                ? TagGenerator.generate(run.getBranch(), run.getCommitSha(), run.getBuildNo())
                : body.getTag());
        artifact.setDigest(body.getDigest());
        artifact.setSize(body.getSize());
        artifact.setCommitSha(StrUtil.isBlank(body.getCommitSha()) ? run.getCommitSha() : body.getCommitSha());
        artifact.setBranch(StrUtil.isBlank(body.getBranch()) ? run.getBranch() : body.getBranch());
        if (existing == null) {
            artifact.setPromoted(0);
            artifactMapper.insert(artifact);
        } else {
            artifactMapper.updateById(artifact);
        }
        return artifact.getId();
    }

    @Override
    public boolean promote(Long id) {
        Artifact artifact = artifactMapper.selectById(id);
        if (artifact == null) {
            throw new ServiceException("制品不存在");
        }
        List<Release> releases = releaseMapper.selectList(Wrappers.<Release>lambdaQuery()
                .eq(Release::getAppId, artifact.getAppId())
                .eq(Release::getArtifactId, id)
                .eq(Release::getStatus, ReleaseStatusEnum.DEPLOYED.getCode()));
        boolean stagingSuccess = releases.stream().anyMatch(release -> {
            AppEnv env = appEnvMapper.selectById(release.getEnvId());
            return env != null && EnvTypeEnum.STAGING.getCode().equals(env.getType());
        });
        if (!stagingSuccess) {
            throw new ServiceException(DevopsError.ARTIFACT_NOT_PROMOTED, "仅 staging 环境发布成功的制品可晋级");
        }
        artifact.setPromoted(1);
        return artifactMapper.updateById(artifact) > 0;
    }

    @Override
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的制品");
        }
        long count = releaseMapper.selectCount(Wrappers.<Release>lambdaQuery().in(Release::getArtifactId, ids));
        if (count > 0) {
            throw new ServiceException("制品已被发布使用，不能删除");
        }
        return artifactMapper.deleteByIds(ids) > 0;
    }

    @Override
    public void clean() {
        int keep = properties.getArtifact().getKeep() == null ? 30 : properties.getArtifact().getKeep();
        List<Long> appIds = artifactMapper.selectList(Wrappers.<Artifact>lambdaQuery()
                        .select(Artifact::getAppId).groupBy(Artifact::getAppId))
                .stream().map(Artifact::getAppId).toList();
        for (Long appId : appIds) {
            List<Artifact> artifacts = artifactMapper.selectList(Wrappers.<Artifact>lambdaQuery()
                    .eq(Artifact::getAppId, appId).orderByDesc(Artifact::getCreateTime));
            if (artifacts.size() <= keep) {
                continue;
            }
            List<Artifact> expired = new ArrayList<>(artifacts.subList(keep, artifacts.size()));
            for (Artifact artifact : expired) {
                // 被发布引用过的制品不清理，保留追溯链
                long used = releaseMapper.selectCount(Wrappers.<Release>lambdaQuery()
                        .eq(Release::getArtifactId, artifact.getId()));
                if (used > 0) {
                    continue;
                }
                artifactMapper.deleteById(artifact.getId());
                auditService.record("clean", "artifact", artifact.getId(), artifact, null);
            }
        }
    }

    private ArtifactVO toVO(Artifact artifact, Map<Long, App> apps) {
        ArtifactVO vo = BeanUtil.copy(artifact, ArtifactVO.class);
        App app = apps.get(artifact.getAppId());
        if (app != null) {
            vo.setAppCode(app.getCode());
            vo.setAppName(app.getName());
        }
        return vo;
    }
}
