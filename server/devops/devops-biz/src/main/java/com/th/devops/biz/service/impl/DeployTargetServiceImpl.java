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
import com.th.devops.biz.util.MaskUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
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
        }
        validateConfig(type, config);
        DeployTarget target = BeanUtil.copy(body, DeployTarget.class);
        target.setConfigCipher(cipherTemplate.encrypt(JsonUtil.toJson(config)));
        target.setStatus(body.getStatus() == null ? 1 : body.getStatus());
        boolean isSuccess = saveOrUpdate(target);
        if (isSuccess) {
            auditService.record("save", "deployTarget", target.getId(), existing,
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
        return removeByIds(ids);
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
                    String kubeconfig = String.valueOf(config.get("kubeconfig"));
                    if (!kubeconfig.contains("clusters:") || !kubeconfig.contains("server:")) {
                        throw new ServiceException("kubeconfig 内容不完整");
                    }
                    probeKubectl(kubeconfig);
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
                require(config, "host");
                require(config, "username");
                if (StrUtil.isBlank(str(config.get("password"))) && StrUtil.isBlank(str(config.get("privateKey")))) {
                    throw new ServiceException("SSH 目标需要密码或私钥");
                }
            }
            case DOCKER -> require(config, "host");
            case K8S -> require(config, "kubeconfig");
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
        com.jcraft.jsch.JSch jsch = new com.jcraft.jsch.JSch();
        String privateKey = config.get("privateKey") == null ? null : String.valueOf(config.get("privateKey"));
        String passphrase = config.get("passphrase") == null ? null : String.valueOf(config.get("passphrase"));
        if (StrUtil.isNotBlank(privateKey)) {
            if (privateKey.contains("BEGIN")) {
                jsch.addIdentity("thops-key", privateKey.getBytes(java.nio.charset.StandardCharsets.UTF_8), null,
                        StrUtil.isBlank(passphrase) ? null
                                : passphrase.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            } else {
                jsch.addIdentity(privateKey, StrUtil.isBlank(passphrase) ? null : passphrase);
            }
        }
        int port = config.get("port") == null ? 22 : Integer.parseInt(String.valueOf(config.get("port")));
        com.jcraft.jsch.Session session = jsch.getSession(String.valueOf(config.get("username")),
                String.valueOf(config.get("host")), port);
        if (StrUtil.isBlank(privateKey)) {
            session.setPassword(String.valueOf(config.get("password")));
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

    private void probeKubectl(String kubeconfig) throws Exception {
        java.nio.file.Path file = java.nio.file.Files.createTempFile("thops-kubeconfig-", ".yaml");
        try {
            java.nio.file.Files.writeString(file, kubeconfig, java.nio.charset.StandardCharsets.UTF_8);
            com.th.devops.biz.util.ProcessUtil.Result result = com.th.devops.biz.util.ProcessUtil.run(
                    List.of("kubectl", "--kubeconfig", file.toString(), "cluster-info"), null, 10);
            if (!result.success()) {
                throw new ServiceException("kubectl 连接失败：" + result.output());
            }
        } catch (java.io.IOException e) {
            throw new ServiceException("kubectl 不可用：" + e.getMessage());
        } finally {
            java.nio.file.Files.deleteIfExists(file);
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
