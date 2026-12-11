package com.th.devops.biz.util;

import com.th.common.core.utils.StrUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * K8s 访问配置：优先使用显式 kubeconfig，支持集群内 ServiceAccount
 */
public final class KubeConfigUtil {

    private static final String SERVICE_ACCOUNT_DIR = "/var/run/secrets/kubernetes.io/serviceaccount";

    private KubeConfigUtil() {
    }

    /**
     * 把部署目标配置写成临时 kubeconfig
     *
     * @param config 部署目标配置
     * @return 临时文件；无可用配置返回 null
     * @throws IOException 写文件失败
     */
    public static Path write(Map<String, Object> config) throws IOException {
        String kubeconfig = str(config.get("kubeconfig"));
        if (StrUtil.isNotBlank(kubeconfig)) {
            return writeTemp(kubeconfig);
        }
        if (!inCluster(config)) {
            return null;
        }
        return writeTemp(inClusterConfig());
    }

    /**
     * 是否启用集群内 ServiceAccount
     *
     * @param config 部署目标配置
     * @return 是否启用
     */
    public static boolean inCluster(Map<String, Object> config) {
        Object value = config.get("inCluster");
        return Boolean.TRUE.equals(value) || "true".equalsIgnoreCase(str(value));
    }

    private static Path writeTemp(String content) throws IOException {
        Path file = Files.createTempFile("thops-kubeconfig-", ".yaml");
        Files.writeString(file, content, StandardCharsets.UTF_8);
        return file;
    }

    private static String inClusterConfig() throws IOException {
        Path dir = Path.of(SERVICE_ACCOUNT_DIR);
        String token = Files.readString(dir.resolve("token"), StandardCharsets.UTF_8).trim();
        String host = System.getenv("KUBERNETES_SERVICE_HOST");
        String port = System.getenv().getOrDefault("KUBERNETES_SERVICE_PORT", "443");
        if (StrUtil.isBlank(host)) {
            throw new IOException("集群内运行缺少 KUBERNETES_SERVICE_HOST");
        }
        Path ca = dir.resolve("ca.crt");
        StringBuilder builder = new StringBuilder();
        builder.append("apiVersion: v1\n")
                .append("kind: Config\n")
                .append("clusters:\n")
                .append("- name: incluster\n")
                .append("  cluster:\n");
        if (Files.exists(ca)) {
            builder.append("    certificate-authority: ").append(ca).append('\n');
        } else {
            builder.append("    insecure-skip-tls-verify: true\n");
        }
        builder.append("    server: https://").append(host).append(':').append(port).append('\n')
                .append("contexts:\n")
                .append("- name: incluster\n")
                .append("  context:\n")
                .append("    cluster: incluster\n")
                .append("    user: incluster\n");
        Path namespaceFile = dir.resolve("namespace");
        if (Files.exists(namespaceFile)) {
            String namespace = Files.readString(namespaceFile, StandardCharsets.UTF_8).trim();
            if (StrUtil.isNotBlank(namespace)) {
                builder.append("    namespace: ").append(namespace).append('\n');
            }
        }
        builder.append("current-context: incluster\n")
                .append("users:\n")
                .append("- name: incluster\n")
                .append("  user:\n")
                .append("    token: ").append(token).append('\n');
        return builder.toString();
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
