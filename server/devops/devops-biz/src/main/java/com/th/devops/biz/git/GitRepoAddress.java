package com.th.devops.biz.git;

import java.net.URI;

/**
 * Git 仓库地址解析
 */
public record GitRepoAddress(String scheme, String host, String port, String path) {

    /**
     * 解析仓库地址
     *
     * @param url 仓库地址，如 https://github.com/owner/repo.git
     * @return 地址
     */
    public static GitRepoAddress parse(String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("仓库地址不能为空");
        }
        URI uri = URI.create(url.trim());
        String scheme = uri.getScheme() == null ? "https" : uri.getScheme();
        String host = uri.getHost();
        if (host == null) {
            throw new IllegalArgumentException("仓库地址不合法");
        }
        int port = uri.getPort();
        String path = uri.getPath() == null ? "" : uri.getPath();
        path = path.replaceAll("^/+", "").replaceAll("/+$", "");
        if (path.endsWith(".git")) {
            path = path.substring(0, path.length() - 4);
        }
        return new GitRepoAddress(scheme, host, port > 0 ? String.valueOf(port) : null, path);
    }

    /**
     * 主机名（含端口）
     *
     * @return host[:port]
     */
    public String authority() {
        return port == null ? host : host + ":" + port;
    }

    /**
     * 仓库 web 根地址
     *
     * @return scheme://host[:port]
     */
    public String webBase() {
        return scheme + "://" + authority();
    }

    /**
     * 按代码源类型推导 API 根地址
     *
     * @param type 1=GitHub 2=Gitee 3=GitLab
     * @return API 根地址
     */
    public String apiBase(int type) {
        return switch (type) {
            case 1 -> "github.com".equalsIgnoreCase(host) ? "https://api.github.com" : webBase() + "/api/v3";
            case 2 -> webBase() + "/api/v5";
            case 3 -> webBase() + "/api/v4";
            default -> throw new IllegalArgumentException("不支持的代码源类型");
        };
    }

    /**
     * 仓库路径，如 owner/repo
     *
     * @return 路径
     */
    public String repoPath() {
        if (path.isBlank()) {
            throw new IllegalArgumentException("仓库地址缺少 owner/repo");
        }
        return path;
    }
}
