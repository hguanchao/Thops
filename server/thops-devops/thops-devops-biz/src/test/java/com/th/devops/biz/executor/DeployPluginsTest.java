package com.th.devops.biz.executor;

import com.th.devops.api.enums.DeployTypeEnum;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeployPluginsTest {

    @Test
    void mapsDeployTypeToPlugin() {
        assertEquals(DeployPlugins.SSH, DeployPlugins.pluginOf(DeployTypeEnum.SSH.getCode()));
        assertEquals(DeployPlugins.DOCKER, DeployPlugins.pluginOf(DeployTypeEnum.DOCKER.getCode()));
        assertEquals(DeployPlugins.K8S, DeployPlugins.pluginOf(DeployTypeEnum.K8S.getCode()));
    }

    @Test
    void rejectsUnknownDeployType() {
        assertThrows(IllegalStateException.class, () -> DeployPlugins.pluginOf(9));
    }

    @Test
    void detectsDeployPlugins() {
        assertTrue(DeployPlugins.isDeployPlugin("ssh-deploy"));
        assertTrue(DeployPlugins.isDeployPlugin("docker-deploy"));
        assertTrue(DeployPlugins.isDeployPlugin("k8s-deploy"));
        assertFalse(DeployPlugins.isDeployPlugin("shell"));
        assertFalse(DeployPlugins.isDeployPlugin("http-check"));
    }
}
