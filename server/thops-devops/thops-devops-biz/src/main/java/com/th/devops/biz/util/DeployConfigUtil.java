package com.th.devops.biz.util;

import com.th.common.core.utils.StrUtil;

import java.util.HashMap;
import java.util.Map;

/**
 * 部署配置拼装
 */
public final class DeployConfigUtil {

    private DeployConfigUtil() {
    }

    /**
     * 拼装执行器使用的部署配置：连接信息 + 已解密的凭据
     *
     * @param host       主机地址
     * @param port       端口
     * @param username   用户名
     * @param credential 已解密的凭据
     * @return 部署配置
     */
    public static Map<String, Object> targetConfig(String host, Integer port, String username,
                                                   Map<String, Object> credential) {
        Map<String, Object> config = new HashMap<>(credential == null ? Map.of() : credential);
        if (StrUtil.isNotBlank(host)) {
            config.put("host", host);
        }
        if (port != null) {
            config.put("port", port);
        }
        if (StrUtil.isNotBlank(username)) {
            config.put("username", username);
        }
        return config;
    }
}
