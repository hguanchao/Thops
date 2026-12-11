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
 * Gitee 实现
 */
@Component
public class GiteeProvider extends AbstractGitProvider {

    public GiteeProvider(DevopsProperties properties) {
        super(properties);
    }

    @Override
    public RepoTypeEnum type() {
        return RepoTypeEnum.GITEE;
    }

    @Override
    protected Map<String, String> authHeaders(String token) {
        // Gitee OpenAPI 使用 access_token 查询参数，不设置 Authorization
        return Map.of();
    }

    @Override
    public String testConnection(String repoUrl, String token) {
        GitRepoAddress address = GitRepoAddress.parse(repoUrl);
        JsonNode node = getJson(address.apiBase(2) + "/repos/" + address.repoPath() + "?" + tokenQuery(token),
                headers(token));
        return text(node, "default_branch");
    }

    @Override
    public List<String> listBranches(String repoUrl, String token) {
        GitRepoAddress address = GitRepoAddress.parse(repoUrl);
        JsonNode node = getJson(address.apiBase(2) + "/repos/" + address.repoPath() + "/branches?"
                + tokenQuery(token), headers(token));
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
        String url = address.apiBase(2) + "/repos/" + address.repoPath() + "/commits?sha=" + branch
                + "&per_page=" + limit + "&" + tokenQuery(token);
        JsonNode node = getJson(url, headers(token));
        List<CommitVO> commits = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                CommitVO vo = new CommitVO();
                vo.setSha(text(item, "sha"));
                JsonNode commit = item.path("commit");
                JsonNode author = commit.path("author");
                vo.setAuthor(author.path("name").isString() ? author.path("name").stringValue() : null);
                vo.setDate(author.path("date").isString() ? author.path("date").stringValue() : null);
                vo.setMessage(commit.path("message").isString() ? commit.path("message").stringValue() : null);
                commits.add(vo);
            }
        }
        return commits;
    }

    @Override
    public WebhookEvent parseWebhook(Map<String, String> headers, String body) {
        JsonNode root = JsonUtil.readTree(body);
        String eventName = headers.get("x-gitee-event");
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
                event.setCommitMessage(nestedText(root, "head_commit", "message"));
                event.setAuthor(nestedText(root, "sender", "login"));
                collectPaths(root, event.getChangedPaths());
            }
            case "Merge Request Hook" -> {
                event.setTriggerType(TriggerTypeEnum.MR.getCode());
                JsonNode attrs = root.path("object_attributes");
                event.setBranch(text(attrs, "source_branch"));
                event.setCommitSha(text(attrs, "sha"));
                event.setBaseSha(text(root.path("pull_request").path("base"), "sha"));
                event.setCommitMessage(text(attrs, "title"));
                event.setAuthor(nestedText(root, "user", "login"));
                event.setChangeNumber(root.path("number").isNumber()
                        ? String.valueOf(root.path("number").intValue())
                        : root.path("pull_request").path("number").isNumber()
                        ? String.valueOf(root.path("pull_request").path("number").intValue()) : null);
            }
            case "Tag Push Hook" -> {
                event.setTriggerType(TriggerTypeEnum.TAG.getCode());
                String ref = text(root, "ref");
                event.setTag(stripRef(ref));
                event.setBranch(stripRef(ref));
                event.setCommitSha(text(root, "after"));
                event.setAuthor(nestedText(root, "sender", "login"));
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
            String url = StrUtil.isNotBlank(baseSha)
                    ? address.apiBase(2) + "/repos/" + address.repoPath() + "/compare/"
                    + baseSha + "..." + headSha
                    : address.apiBase(2) + "/repos/" + address.repoPath() + "/commits/" + headSha;
            url = url + (url.contains("?") ? "&" : "?") + tokenQuery(token);
            JsonNode node = getJson(url, headers(token));
            List<CodeDiff.FileDiff> files = new ArrayList<>();
            JsonNode list = node == null ? null : node.path("files");
            if (list != null && list.isArray()) {
                for (JsonNode item : list) {
                    String path = text(item, "filename");
                    if (path == null) {
                        path = text(item, "new_path");
                    }
                    files.add(new CodeDiff.FileDiff(path, text(item, "patch")));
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
            String base = address.apiBase(2) + "/repos/" + address.repoPath();
            String url;
            if (TriggerTypeEnum.MR.getCode().equals(event.getTriggerType())
                    && event.getChangeNumber() != null) {
                url = base + "/pulls/" + event.getChangeNumber() + "/files";
            } else if (TriggerTypeEnum.TAG.getCode().equals(event.getTriggerType())
                    && event.getCommitSha() != null) {
                url = base + "/commits/" + event.getCommitSha();
            } else {
                return List.of();
            }
            url = url + (url.contains("?") ? "&" : "?") + tokenQuery(token);
            JsonNode node = getJson(url, headers(token));
            List<String> paths = new ArrayList<>();
            JsonNode files = node == null ? null : (node.isArray() ? node : node.path("files"));
            if (files != null && files.isArray()) {
                for (JsonNode item : files) {
                    String path = item.isString() ? item.stringValue() : text(item, "filename");
                    if (path == null) {
                        path = text(item, "new_path");
                    }
                    if (path != null && !paths.contains(path)) {
                        paths.add(path);
                    }
                }
            }
            return paths;
        } catch (Exception e) {
            return List.of();
        }
    }

    @Override
    public boolean verifyWebhook(String secret, Map<String, String> headers, String body) {
        String token = headers.get("x-gitee-token");
        return token != null && CryptoUtil.signatureEquals(token, secret);
    }

    private String tokenQuery(String token) {
        return token == null ? "access_token=" : "access_token=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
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
        String delivery = headers.get("x-gitee-request-id");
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
