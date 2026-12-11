package com.th.devops.biz.insight;

import com.th.devops.api.entity.Pipeline;
import com.th.devops.api.entity.Run;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.AppMemberMapper;
import com.th.devops.biz.mapper.ApprovalMapper;
import com.th.devops.biz.mapper.ArtifactMapper;
import com.th.devops.biz.mapper.NotifyChannelMapper;
import com.th.devops.biz.mapper.PipelineMapper;
import com.th.devops.biz.mapper.ProjectMapper;
import com.th.devops.biz.mapper.ReleaseMapper;
import com.th.devops.biz.mapper.RepoMapper;
import com.th.devops.biz.mapper.RunMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 审计前后值加载：按审计对象加载实体快照
 */
@Component
@RequiredArgsConstructor
public class AuditSnapshotService {

    private final AppMapper appMapper;
    private final AppMemberMapper appMemberMapper;
    private final PipelineMapper pipelineMapper;
    private final RepoMapper repoMapper;
    private final ProjectMapper projectMapper;
    private final ArtifactMapper artifactMapper;
    private final ReleaseMapper releaseMapper;
    private final ApprovalMapper approvalMapper;
    private final RunMapper runMapper;
    private final NotifyChannelMapper notifyChannelMapper;

    /**
     * 加载对象快照
     *
     * @param target 审计对象
     * @param id     对象id
     * @return 实体；不支持或不存在返回 null
     */
    public Object load(String target, Object id) {
        Long key = toLong(id);
        if (key == null) {
            return null;
        }
        return switch (target) {
            case "app" -> appMapper.selectById(key);
            case "appMember" -> appMemberMapper.selectById(key);
            case "pipeline" -> pipelineSnapshot(pipelineMapper.selectById(key));
            case "repo" -> repoMapper.selectById(key);
            case "project" -> projectMapper.selectById(key);
            case "artifact" -> artifactMapper.selectById(key);
            case "release" -> releaseMapper.selectById(key);
            case "approval" -> approvalMapper.selectById(key);
            case "run" -> runSnapshot(runMapper.selectById(key));
            case "notifyChannel" -> notifyChannelMapper.selectById(key);
            default -> null;
        };
    }

    private Object pipelineSnapshot(Pipeline pipeline) {
        if (pipeline == null) {
            return null;
        }
        Map<String, Object> view = new HashMap<>();
        view.put("id", pipeline.getId());
        view.put("appId", pipeline.getAppId());
        view.put("code", pipeline.getCode());
        view.put("name", pipeline.getName());
        view.put("status", pipeline.getStatus());
        view.put("currentVersion", pipeline.getCurrentVersion());
        return view;
    }

    private Object runSnapshot(Run run) {
        if (run == null) {
            return null;
        }
        Map<String, Object> view = new HashMap<>();
        view.put("id", run.getId());
        view.put("appId", run.getAppId());
        view.put("pipelineId", run.getPipelineId());
        view.put("version", run.getVersion());
        view.put("triggerType", run.getTriggerType());
        view.put("branch", run.getBranch());
        view.put("commitSha", run.getCommitSha());
        view.put("envId", run.getEnvId());
        view.put("status", run.getStatus());
        view.put("buildNo", run.getBuildNo());
        return view;
    }

    private Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text) {
            try {
                return Long.valueOf(text);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
