package com.th.devops.biz.util;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KubeConfigUtilTest {

    @Test
    void writesExplicitKubeconfig() throws Exception {
        String content = "apiVersion: v1\nkind: Config\n";
        Path file = KubeConfigUtil.write(Map.of("kubeconfig", content));
        assertNotNull(file);
        try {
            assertEquals(content, Files.readString(file));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    void detectsInClusterFlag() {
        assertTrue(KubeConfigUtil.inCluster(Map.of("inCluster", true)));
        assertTrue(KubeConfigUtil.inCluster(Map.of("inCluster", "true")));
        assertFalse(KubeConfigUtil.inCluster(Map.of()));
    }

    @Test
    void returnsNullWithoutKubeconfigOrInCluster() throws Exception {
        assertNull(KubeConfigUtil.write(Map.of()));
    }
}
