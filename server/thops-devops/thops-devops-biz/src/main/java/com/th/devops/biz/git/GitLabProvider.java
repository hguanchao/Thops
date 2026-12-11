package com.th.devops.biz.git;

import com.th.common.core.utils.CryptoUtil;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.StrUtil;
import com.th.devops.api.enums.RepoTypeEnum;
import com.th.devops.api.enums.TriggerTypeEnum;
import com.th.devops.api.vo.CommitVO;
import com.th.devops.biz.config.DevopsProperties;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * GitLab 实现
 */
@Component
public class GitLabProvider extends AbstractGitProvider {

    public GitLabProvider(DevopsProperties properties) {
        super(properties);
    }

    @Override
    public RepoTypeEnum type() {
        return RepoTypeEnum.GITLAB;
    }

    @Override
    protected Map<String, String> authHeaders(String token) {
        return Map.of("PRIVATE-TOKEN", token);
    }

    @Override
    public String testConnection(String repoUrl, String token) {
        GitRepoAddress address = GitRepoAddress.parse(repoUrl);
        JsonNode node = getJson(address.apiBase(3) + "/projects/" + projectId(address), headers(token));
        return text(node, "default_branch");
    }

    @Override
    public List<String> listBranches(String repoUrl, String token) {
        GitRepoAddress address = GitRepoAddress.parse(repoUrl);
        JsonNode node = getJson(address.apiBase(3) + "/projects/" + projectId(address)
                + "/repository/branches?per_page=100", headers(token));
        List<String> branches = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                String name = text(item, "name");
                if (name != null) {
                    branches.add(name);
                }
            }
        }
        return branches;
    }

    @Override
    public List<CommitVO> listCommits(String repoUrl, String token, String branch, int limit) {
        GitRepoAddress address = GitRepoAddress.parse(repoUrl);
        String url = address.apiBase(3) + "/projects/" + projectId(address)
                + "/repository/commits?per_page=" + limit + "&ref_name=" + branch;
        JsonNode node = getJson(url, headers(token));
        List<CommitVO> commits = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                CommitVO vo = new CommitVO();
                vo.setSha(text(item, "id"));
                vo.setAuthor(text(item, "author_name"));
                vo.setDate(text(item, "authored_date"));
                vo.setMessage(text(item, "message"));
                commits.add(vo);
            }
        }
        return commits;
    }

    @Override
    public WebhookEvent parseWebhook(Map<String, String> headers, String body) {
        JsonNode root = JsonUtil.readTree(body);
        String eventName = headers.get("x-gitlab-event");
        if (eventName == null) {
            return null;
        }
        WebhookEvent event = new WebhookEvent();
        event.setEvent(eventName);
        event.setDeliveryId(delivery(headers, body));
        switch (eventName) {
            case "Push Hook" -> {
                event.setTriggerType(TriggerTypeEnum.PUSH.getCode());
                event.setBranch(stripRef(text(root, "ref")));
                event.setCommitSha(text(root, "after"));
                event.setBaseSha(text(root, "before"));
                JsonNode commits = root.path("commits");
                if (commits.isArray() && !commits.isEmpty()) {
                    JsonNode first = commits.get(0);
                    event.setCommitMessage(text(first, "message"));
                    event.setAuthor(nestedText(first, "author", "name"));
                }
                event.setAuthor(event.getAuthor() != null ? event.getAuthor() : text(root, "user_username"));
                collectPaths(root, event.getChangedPaths());
            }
            case "Merge Request Hook" -> {
                event.setTriggerType(TriggerTypeEnum.MR.getCode());
                JsonNode attrs = root.path("object_attributes");
                event.setBranch(text(attrs, "source_branch"));
                event.setCommitSha(nestedText(attrs, "last_commit", "id"));
                event.setBaseSha(nestedText(root, "diff_refs", "base_sha"));
                event.setCommitMessage(text(attrs, "title"));
                event.setAuthor(nestedText(root, "user", "username"));
                event.setChangeNumber(attrs.path("iid").isNumber()
                        ? String.valueOf(attrs.path("iid").intValue()) : null);
            }
            case "Tag Push Hook" -> {
                event.setTriggerType(TriggerTypeEnum.TAG.getCode());
                String ref = stripRef(text(root, "ref"));
                event.setTag(ref);
                event.setBranch(ref);
                event.setCommitSha(text(root, "after"));
                event.setAuthor(text(root, "user_name"));
            }
            default -> {
                return null;
            }
        }
        return event;
    }

    @Override
    public CodeDiff diff(String repoUrl, String token, String baseSha, String headSha) {
        try {
            GitRepoAddress address = GitRepoAddress.parse(repoUrl);
            String project = URLEncoder.encode(address.repoPath(), StandardCharsets.UTF_8);
            String url = StrUtil.isNotBlank(baseSha)
                    ? address.apiBase(3) + "/projects/" + project + "/repository/compare?from="
                    + baseSha + "&to=" + headSha
                    : address.apiBase(3) + "/projects/" + project + "/repository/commits/"
                    + headSha + "/diff";
            JsonNode node = getJson(url, headers(token));
            List<CodeDiff.FileDiff> files = new ArrayList<>();
            JsonNode list = node == null ? null : node.isArray() ? node : node.path("diffs");
            if (list != null && list.isArray()) {
                for (JsonNode item : list) {
                    files.add(new CodeDiff.FileDiff(text(item, "new_path"), text(item, "diff")));
                }
            }
            return new CodeDiff(baseSha, headSha, files);
        } catch (Exception e) {
            return new CodeDiff(baseSha, headSha, List.of());
        }
    }

    @Override
    public List<String> changedPaths(String repoUrl, String token, WebhookEvent event) {
        try {
            GitRepoAddress address = GitRepoAddress.parse(repoUrl);
            String project = URLEncoder.encode(address.repoPath(), StandardCharsets.UTF_8);
            String url;
            if (TriggerTypeEnum.MR.getCode().equals(event.getTriggerType())
                    && event.getChangeNumber() != null) {
                url = address.apiBase(3) + "/projects/" + project + "/merge_requests/"
                        + event.getChangeNumber() + "/changes";
            } else if (TriggerTypeEnum.TAG.getCode().equals(event.getTriggerType())
                    && event.getCommitSha() != null) {
                url = address.apiBase(3) + "/projects/" + project + "/repository/commits/"
                        + event.getCommitSha() + "/diff";
            } else {
                return List.of();
            }
            JsonNode node = getJson(url, headers(token));
            List<String> paths = new ArrayList<>();
            JsonNode changes = node == null ? null : node.path("changes");
            if (changes != null && changes.isArray()) {
                for (JsonNode item : changes) {
                    addPath(paths, text(item, "new_path"));
                    addPath(paths, text(item, "old_path"));
                }
            } else if (node != null && node.isArray()) {
                for (JsonNode item : node) {
                    addPath(paths, text(item, "new_path"));
                    addPath(paths, text(item, "old_path"));
                }
            }
            return paths;
        } catch (Exception e) {
            return List.of();
        }
    }

    private void addPath(List<String> paths, String path) {
        if (path != null && !paths.contains(path)) {
            paths.add(path);
        }
    }

    @Override
    public boolean verifyWebhook(String secret, Map<String, String> headers, String body) {
        String token = headers.get("x-gitlab-token");
        return token != null && CryptoUtil.signatureEquals(token, secret);
    }

    private String projectId(GitRepoAddress address) {
        return URLEncoder.encode(address.repoPath(), StandardCharsets.UTF_8);
    }

    private String stripRef(String ref) {
        if (ref == null) {
            return null;
        }
        if (ref.startsWith("refs/heads/")) {
            return ref.substring("refs/heads/".length());
        }
        if (ref.startsWith("refs/tags/")) {
            return ref.substring("refs/tags/".length());
        }
        return ref;
    }

    private String delivery(Map<String, String> headers, String body) {
        String delivery = headers.get("x-gitlab-event-uuid");
        if (delivery == null) {
            delivery = headers.get("x-gitlab-webhook-uuid");
        }
        return delivery != null ? delivery : CryptoUtil.sha256Hex(body);
    }

    private void collectPaths(JsonNode root, List<String> paths) {
        JsonNode commits = root.path("commits");
        if (!commits.isArray()) {
            return;
        }
        for (JsonNode commit : commits) {
            for (String key : List.of("added", "modified", "removed")) {
                JsonNode files = commit.path(key);
                if (files.isArray()) {
                    for (JsonNode file : files) {
                        if (file.isString()) {
                            paths.add(file.stringValue());
                        }
                    }
                }
            }
        }
    }
}
