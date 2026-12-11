package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.jdbc.provider.Page;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.dto.DeployTargetDTO;
import com.th.devops.api.dto.query.DeployTargetQuery;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.DeployTarget;
import com.th.devops.api.enums.TargetTypeEnum;
import com.th.devops.api.vo.ConnectTestVO;
import com.th.devops.api.vo.DeployTargetVO;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.DeployTargetMapper;
import com.th.devops.biz.service.IDeployTargetService;
import com.th.devops.biz.util.KubeConfigUtil;
import com.th.devops.biz.util.MaskUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 部署目标服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeployTargetServiceImpl extends ServiceImpl<DeployTargetMapper, DeployTarget>
        implements IDeployTargetService {

    private final CipherTemplate cipherTemplate;
    private final AppEnvMapper appEnvMapper;
    private final AuditService auditService;

    @Override
    public IPage<DeployTargetVO> pageList(DeployTargetQuery body) {
        LambdaQueryWrapper<DeployTarget> wrapper = Wrappers.<DeployTarget>lambdaQuery()
                .eq(ObjUtil.isNotEmpty(body.getEnvId()), DeployTarget::getEnvId, body.getEnvId())
                .eq(ObjUtil.isNotEmpty(body.getType()), DeployTarget::getType, body.getType())
                .like(StrUtil.isNotBlank(body.getName()), DeployTarget::getName, body.getName())
                .orderByDesc(DeployTarget::getCreateTime);
        IPage<DeployTarget> page = page(Page.create(body), wrapper);
        IPage<DeployTargetVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toVO).toList());
        return result;
    }

    @Override
    public boolean save(DeployTargetDTO body) {
        TargetTypeEnum type = TargetTypeEnum.of(body.getType());
        if (type == null) {
            throw new ServiceException("部署目标类型不合法");
        }
        DeployTarget existing = ObjUtil.isEmpty(body.getId()) ? null : getById(body.getId());
        if (ObjUtil.isNotEmpty(body.getId()) && existing == null) {
            throw new ServiceException("部署目标不存在");
        }
        Map<String, Object> config = body.getConfig();
        if ((config == null || config.isEmpty()) && existing != null) {
            // 编辑时未传配置表示沿用原配置
            config = decryptConfig(existing);
        } else if (type == TargetTypeEnum.SSH && existing != null) {
            // 掩码回显后密码/私钥留空，编辑时沿用原主机凭据
            config = mergeSshSecrets(config, decryptConfig(existing));
        }
        validateConfig(type, config);
        DeployTarget target = BeanUtil.copy(body, DeployTarget.class);
        target.setConfigCipher(cipherTemplate.encrypt(JsonUtil.toJson(config)));
        target.setStatus(body.getStatus() == null ? 1 : body.getStatus());
        boolean isSuccess = saveOrUpdate(target);
        if (isSuccess) {
            Object before = existing == null ? null : Map.of("envId", existing.getEnvId(),
                    "name", existing.getName(), "type", existing.getType(),
                    "config", MaskUtil.maskConfig(decryptConfig(existing)));
            auditService.record("save", "deployTarget", target.getId(), before,
                    Map.of("envId", target.getEnvId(), "name", target.getName(),
                            "type", target.getType(), "config", MaskUtil.maskConfig(config)));
        }
        return isSuccess;
    }

    @Override
    public DeployTargetVO detail(Long id) {
        DeployTarget target = getById(id);
        if (target == null) {
            throw new ServiceException("部署目标不存在");
        }
        return toVO(target);
    }

    @Override
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的部署目标");
        }
        long count = appEnvMapper.selectCount(Wrappers.<AppEnv>lambdaQuery().in(AppEnv::getTargetId, ids));
        if (count > 0) {
            throw new ServiceException("部署目标已被应用环境使用，请先解绑");
        }
        List<DeployTarget> targets = listByIds(ids);
        boolean removed = removeByIds(ids);
        if (removed) {
            for (DeployTarget target : targets) {
                auditService.record("deleted", "deployTarget", target.getId(),
                        Map.of("envId", target.getEnvId(), "name", target.getName(), "type", target.getType(),
                                "config", MaskUtil.maskConfig(decryptConfig(target))), null);
            }
        }
        return removed;
    }

    @Override
    public ConnectTestVO test(Long id) {
        DeployTarget target = getById(id);
        if (target == null) {
            throw new ServiceException("部署目标不存在");
        }
        Map<String, Object> config = decryptConfig(target);
        long start = System.currentTimeMillis();
        ConnectTestVO vo = new ConnectTestVO();
        try {
            switch (TargetTypeEnum.of(target.getType())) {
                case SSH -> probeSsh(config);
                case DOCKER -> {
                    String host = String.valueOf(config.get("host"));
                    if (host.startsWith("unix://")) {
                        java.nio.file.Path socket = java.nio.file.Path.of(host.substring("unix://".length()));
                        if (!java.nio.file.Files.exists(socket)) {
                            throw new ServiceException("Docker socket 不存在：" + socket);
                        }
                    } else {
                        URI uri = URI.create(host);
                        probeTcp(uri.getHost(), uri.getPort() > 0 ? uri.getPort() : 2375);
                    }
                }
                case K8S -> {
                    Path kubeconfig = KubeConfigUtil.write(config);
                    if (kubeconfig == null) {
                        throw new ServiceException("kubeconfig 或 inCluster 未配置");
                    }
                    try {
                        probeKubectl(kubeconfig);
                    } finally {
                        Files.deleteIfExists(kubeconfig);
                    }
                }
            }
            vo.setPassed(true);
            vo.setMessage("连接成功");
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            vo.setPassed(false);
            vo.setMessage(e.getMessage());
        }
        vo.setLatencyMs(System.currentTimeMillis() - start);
        return vo;
    }

    @Override
    public Map<String, Object> decryptConfig(DeployTarget target) {
        if (target == null || StrUtil.isBlank(target.getConfigCipher())) {
            return Map.of();
        }
        String json = cipherTemplate.decrypt(target.getConfigCipher());
        Map<String, Object> config = JsonUtil.toBean(json, Map.class);
        return config == null ? Map.of() : config;
    }

    private void validateConfig(TargetTypeEnum type, Map<String, Object> config) {
        if (config == null || config.isEmpty()) {
            throw new ServiceException("部署目标配置不能为空");
        }
        switch (type) {
            case SSH -> {
                List<Map<String, Object>> hosts = sshHosts(config);
                if (hosts.isEmpty()) {
                    throw new ServiceException("SSH 目标未配置主机");
                }
                for (Map<String, Object> host : hosts) {
                    validateSshHost(host);
                }
            }
            case DOCKER -> require(config, "host");
            case K8S -> {
                if (StrUtil.isBlank(str(config.get("kubeconfig"))) && !KubeConfigUtil.inCluster(config)) {
                    throw new ServiceException("K8s 目标需要 kubeconfig 或 inCluster=true");
                }
            }
        }
    }

    private void require(Map<String, Object> config, String key) {
        if (StrUtil.isBlank(str(config.get(key)))) {
            throw new ServiceException("部署目标配置缺少字段：" + key);
        }
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private void probeSsh(Map<String, Object> config) throws Exception {
        List<Map<String, Object>> hosts = sshHosts(config);
        if (hosts.isEmpty()) {
            throw new ServiceException("SSH 目标未配置主机");
        }
        for (Map<String, Object> host : hosts) {
            connectSsh(host);
        }
    }

    private void connectSsh(Map<String, Object> host) throws Exception {
        com.jcraft.jsch.JSch jsch = new com.jcraft.jsch.JSch();
        String privateKey = str(host.get("privateKey"));
        String passphrase = str(host.get("passphrase"));
        if (StrUtil.isNotBlank(privateKey)) {
            if (privateKey.contains("BEGIN")) {
                jsch.addIdentity("thops-key", privateKey.getBytes(StandardCharsets.UTF_8), null,
                        StrUtil.isBlank(passphrase) ? null : passphrase.getBytes(StandardCharsets.UTF_8));
            } else {
                jsch.addIdentity(privateKey, StrUtil.isBlank(passphrase) ? null : passphrase);
            }
        }
        int port = host.get("port") == null ? 22 : Integer.parseInt(str(host.get("port")));
        com.jcraft.jsch.Session session = jsch.getSession(str(host.get("username")), str(host.get("host")), port);
        if (StrUtil.isBlank(privateKey)) {
            session.setPassword(str(host.get("password")));
        }
        java.util.Properties sshConfig = new java.util.Properties();
        sshConfig.put("StrictHostKeyChecking", "no");
        session.setConfig(sshConfig);
        session.setTimeout(5000);
        try {
            session.connect(5000);
        } finally {
            session.disconnect();
        }
    }

    private void probeKubectl(Path kubeconfig) throws Exception {
        try {
            com.th.devops.biz.util.ProcessUtil.Result result = com.th.devops.biz.util.ProcessUtil.run(
                    List.of("kubectl", "--kubeconfig", kubeconfig.toString(), "cluster-info"), null, 10);
            if (!result.success()) {
                throw new ServiceException("kubectl 连接失败：" + result.output());
            }
        } catch (java.io.IOException e) {
            throw new ServiceException("kubectl 不可用：" + e.getMessage());
        }
    }

    private Map<String, Object> mergeSshSecrets(Map<String, Object> config, Map<String, Object> existing) {
        for (String key : List.of("password", "privateKey", "passphrase")) {
            if (isMaskedOrBlank(config.get(key))) {
                config.put(key, existing.get(key));
            }
        }
        List<Map<String, Object>> newHosts = sshHosts(config);
        List<Map<String, Object>> oldHosts = sshHosts(existing);
        for (Map<String, Object> host : newHosts) {
            Map<String, Object> old = oldHosts.stream()
                    .filter(item -> str(item.get("host")).equals(str(host.get("host")))
                            && portOf(item).equals(portOf(host)))
                    .findFirst().orElse(null);
            if (old == null) {
                continue;
            }
            for (String key : List.of("password", "privateKey", "passphrase")) {
                if (isMaskedOrBlank(host.get(key))) {
                    host.put(key, old.get(key));
                }
            }
        }
        Map<String, Object> result = new HashMap<>(config);
        result.put("hosts", newHosts);
        result.remove("host");
        return result;
    }

    private boolean isMaskedOrBlank(Object value) {
        String text = str(value);
        return StrUtil.isBlank(text) || text.contains("******");
    }

    private String portOf(Map<String, Object> host) {
        String port = str(host.get("port"));
        return StrUtil.isBlank(port) ? "22" : port;
    }

    private List<Map<String, Object>> sshHosts(Map<String, Object> config) {
        Object hosts = config.get("hosts");
        List<Map<String, Object>> result = new ArrayList<>();
        if (hosts instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    Map<String, Object> host = new HashMap<>(config);
                    map.forEach((key, value) -> host.put(String.valueOf(key), value));
                    host.remove("hosts");
                    result.add(host);
                }
            }
        }
        if (result.isEmpty() && StrUtil.isNotBlank(str(config.get("host")))) {
            result.add(config);
        }
        return result;
    }

    private void validateSshHost(Map<String, Object> host) {
        require(host, "host");
        require(host, "username");
        if (StrUtil.isBlank(str(host.get("password"))) && StrUtil.isBlank(str(host.get("privateKey")))) {
            throw new ServiceException("SSH 目标需要密码或私钥");
        }
    }

    private void probeTcp(String host, int port) throws Exception {
        if (StrUtil.isBlank(host)) {
            throw new ServiceException("主机地址为空");
        }
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 5000);
        }
    }

    private DeployTargetVO toVO(DeployTarget target) {
        DeployTargetVO vo = BeanUtil.copy(target, DeployTargetVO.class);
        vo.setConfig(MaskUtil.maskConfig(decryptConfig(target)));
        return vo;
    }
}
