package com.th.devops.biz.executor;

import com.th.devops.api.enums.DeployTypeEnum;

/**
 * 部署方式与部署插件编码的对应关系
 */
public final class DeployPlugins {

    public static final String SSH = "ssh-deploy";
    public static final String DOCKER = "docker-deploy";
    public static final String K8S = "k8s-deploy";

    private DeployPlugins() {
    }

    /**
     * 部署方式对应的插件编码
     *
     * @param deployType 部署方式
     * @return 插件编码
     */
    public static String pluginOf(Integer deployType) {
        DeployTypeEnum type = DeployTypeEnum.of(deployType);
        if (type == null) {
            throw new IllegalStateException("部署方式不合法");
        }
        return switch (type) {
            case SSH -> SSH;
            case DOCKER -> DOCKER;
            case K8S -> K8S;
        };
    }

    /**
     * 是否部署插件
     *
     * @param plugin 插件编码
     * @return 是否部署插件
     */
    public static boolean isDeployPlugin(String plugin) {
        return SSH.equals(plugin) || DOCKER.equals(plugin) || K8S.equals(plugin);
    }
}
