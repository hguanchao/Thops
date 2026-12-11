package com.th.devops.biz.git;

import com.th.common.core.utils.CryptoUtil;
import com.th.common.core.utils.StrUtil;
import com.th.devops.api.enums.RepoTypeEnum;
import com.th.devops.api.enums.TriggerTypeEnum;
import com.th.devops.api.vo.CommitVO;
import com.th.devops.biz.config.DevopsProperties;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * GitHub 实现
 */
@Component
public class GitHubProvider extends AbstractGitProvider {

    public GitHubProvider(DevopsProperties properties) {
        super(properties);
    }

    @Override
    public RepoTypeEnum type() {
        return RepoTypeEnum.GITHUB;
    }

    @Override
    protected Map<String, String> authHeaders(String token) {
        return Map.of("Authorization", "Bearer " + token);
    }

    @Override
    public String testConnection(String repoUrl, String token) {
        GitRepoAddress address = GitRepoAddress.parse(repoUrl);
        JsonNode node = getJson(address.apiBase(1) + "/repos/" + address.repoPath(), headers(token));
        return text(node, "default_branch");
    }

    @Override
    public List<String> listBranches(String repoUrl, String token) {
        GitRepoAddress address = GitRepoAddress.parse(repoUrl);
        JsonNode node = getJson(address.apiBase(1) + "/repos/" + address.repoPath() + "/branches?per_page=100",
                headers(token));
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
        String url = address.apiBase(1) + "/repos/" + address.repoPath()
                + "/commits?per_page=" + limit + "&sha=" + branch;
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
        JsonNode root = com.th.common.core.utils.JsonUtil.readTree(body);
        WebhookEvent event = new WebhookEvent();
        event.setEvent(headers.get("x-github-event"));
        event.setDeliveryId(defaultDelivery(headers, "x-github-delivery", body));
        String branch = "";
        if (event.getEvent() == null) {
            return null;
        }
        switch (event.getEvent()) {
            case "push" -> {
                event.setTriggerType(TriggerTypeEnum.PUSH.getCode());
                branch = stripRef(text(root, "ref"));
                event.setBranch(branch);
                event.setCommitSha(text(root, "after"));
                event.setBaseSha(text(root, "before"));
                event.setCommitMessage(root.path("head_commit").path("message").isString()
                        ? root.path("head_commit").path("message").stringValue() : null);
                event.setAuthor(nestedText(root, "sender", "login"));
                collectPaths(root, event.getChangedPaths());
            }
            case "pull_request" -> {
                event.setTriggerType(TriggerTypeEnum.MR.getCode());
                JsonNode pr = root.path("pull_request");
                event.setBranch(nestedText(pr, "head", "ref"));
                event.setCommitSha(nestedText(pr, "head", "sha"));
                event.setBaseSha(nestedText(pr, "base", "sha"));
                event.setCommitMessage(text(pr, "title"));
                event.setAuthor(nestedText(root, "sender", "login"));
                event.setChangeNumber(pr.path("number").isNumber()
                        ? String.valueOf(pr.path("number").intValue()) : text(root, "number"));
            }
            case "create" -> {
                if ("tag".equals(text(root, "ref_type"))) {
                    event.setTriggerType(TriggerTypeEnum.TAG.getCode());
                    event.setTag(text(root, "ref"));
                    event.setBranch(text(root, "ref"));
                    event.setCommitSha(text(root, "sha"));
                    event.setAuthor(nestedText(root, "sender", "login"));
                }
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
                    ? address.apiBase(1) + "/repos/" + address.repoPath() + "/compare/"
                    + baseSha + "..." + headSha
                    : address.apiBase(1) + "/repos/" + address.repoPath() + "/commits/" + headSha;
            JsonNode node = getJson(url, headers(token));
            List<CodeDiff.FileDiff> files = new ArrayList<>();
            JsonNode list = node == null ? null : node.path("files");
            if (list != null && list.isArray()) {
                for (JsonNode item : list) {
                    files.add(new CodeDiff.FileDiff(text(item, "filename"), text(item, "patch")));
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
            String url;
            String field;
            if (TriggerTypeEnum.MR.getCode().equals(event.getTriggerType())
                    && event.getChangeNumber() != null) {
                url = address.apiBase(1) + "/repos/" + address.repoPath()
                        + "/pulls/" + event.getChangeNumber() + "/files?per_page=100";
                field = "filename";
            } else if (TriggerTypeEnum.TAG.getCode().equals(event.getTriggerType())
                    && event.getCommitSha() != null) {
                url = address.apiBase(1) + "/repos/" + address.repoPath()
                        + "/commits/" + event.getCommitSha();
                field = "filename";
            } else {
                return List.of();
            }
            JsonNode node = getJson(url, headers(token));
            List<String> paths = new ArrayList<>();
            if (node != null && node.isArray()) {
                for (JsonNode item : node) {
                    String path = text(item, field);
                    if (path != null) {
                        paths.add(path);
                    }
                }
            } else if (node != null && node.path("files").isArray()) {
                for (JsonNode item : node.path("files")) {
                    String path = text(item, field);
                    if (path != null) {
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
        String signature = headers.get("x-hub-signature-256");
        if (signature == null) {
            return false;
        }
        String expected = "sha256=" + CryptoUtil.hmacSha256Hex(body, secret);
        return CryptoUtil.signatureEquals(expected, signature);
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

    private String defaultDelivery(Map<String, String> headers, String header, String body) {
        String delivery = headers.get(header);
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
