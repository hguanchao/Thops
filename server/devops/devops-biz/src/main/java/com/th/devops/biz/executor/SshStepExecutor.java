package com.th.devops.biz.executor;

import com.jcraft.jsch.ChannelExec;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * SSH 部署：多主机顺序执行，失败即停
 */
@Slf4j
@Component
public class SshStepExecutor implements StepExecutor {

    @Override
    public boolean support(String plugin) {
        return "ssh-deploy".equals(plugin);
    }

    @Override
    @SuppressWarnings("unchecked")
    public StepResult execute(StepContext context) {
        String script = firstNonBlank(str(context.getTaskParams().get("script")),
                str(context.getDeployParams().get("script")));
        if (StrUtil.isBlank(script)) {
            return StepResult.fail(1, "SSH 部署缺少 script 参数", String.join("\n", context.getLogs()));
        }
        List<Map<String, Object>> hosts = resolveHosts(context.getTargetConfig());
        if (hosts.isEmpty()) {
            return StepResult.fail(1, "SSH 目标未配置主机", String.join("\n", context.getLogs()));
        }
        String artifactPath = firstNonBlank(str(context.getTaskParams().get("artifactPath")),
                str(context.getDeployParams().get("artifactPath")));
        String targetDir = firstNonBlank(str(context.getDeployParams().get("targetDir")),
                str(context.getTaskParams().get("targetDir")));
        StringBuilder logBuilder = new StringBuilder();
        for (Map<String, Object> host : hosts) {
            String hostName = str(host.get("host"));
            int port = host.get("port") == null ? 22 : Integer.parseInt(str(host.get("port")));
            context.log("[SSH] 连接 " + hostName + ":" + port);
            Session session = null;
            try {
                session = connect(host, port);
                if (StrUtil.isNotBlank(artifactPath) && targetDir != null) {
                    upload(session, Path.of(artifactPath), targetDir, context);
                }
                ExecResult result = exec(session, script);
                logBuilder.append("[SSH] ").append(hostName).append('\n').append(result.output());
                context.log("[SSH] " + hostName + " 退出码=" + result.exitCode());
                if (result.exitCode() != 0) {
                    return StepResult.fail(result.exitCode(),
                            "主机 " + hostName + " 部署脚本失败，退出码 " + result.exitCode(), logBuilder.toString());
                }
            } catch (ServiceException e) {
                throw e;
            } catch (Exception e) {
                return StepResult.fail(1, "主机 " + hostName + " 连接或执行失败：" + e.getMessage(),
                        logBuilder.toString());
            } finally {
                if (session != null) {
                    session.disconnect();
                }
            }
        }
        return StepResult.success(logBuilder.toString());
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> resolveHosts(Map<String, Object> config) {
        List<Map<String, Object>> result = new ArrayList<>();
        Object hosts = config.get("hosts");
        if (hosts instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    Map<String, Object> merged = new HashMap<>(config);
                    merged.putAll((Map<String, Object>) map);
                    merged.remove("hosts");
                    result.add(merged);
                }
            }
        } else if (StrUtil.isNotBlank(str(config.get("host")))) {
            result.add(config);
        }
        return result;
    }

    private Session connect(Map<String, Object> host, int port) throws Exception {
        JSch jsch = new JSch();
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
        Session session = jsch.getSession(str(host.get("username")), str(host.get("host")), port);
        if (StrUtil.isNotBlank(privateKey)) {
            // 私钥认证
        } else {
            session.setPassword(str(host.get("password")));
        }
        Properties config = new Properties();
        config.put("StrictHostKeyChecking", "no");
        session.setConfig(config);
        session.setTimeout(10000);
        session.connect(10000);
        return session;
    }

    private void upload(Session session, Path file, String targetDir, StepContext context) throws Exception {
        if (!Files.exists(file)) {
            throw new ServiceException("待上传文件不存在：" + file);
        }
        context.log("[SSH] 上传 " + file.getFileName() + " 到 " + targetDir);
        ChannelSftp sftp = (ChannelSftp) session.openChannel("sftp");
        sftp.connect(10000);
        try {
            sftp.mkdir(targetDir);
        } catch (Exception ignored) {
            // 目录已存在时忽略
        }
        sftp.put(file.toString(), targetDir + "/" + file.getFileName());
        sftp.disconnect();
    }

    private ExecResult exec(Session session, String script) throws Exception {
        ChannelExec channel = (ChannelExec) session.openChannel("exec");
        channel.setCommand("bash -s");
        ByteArrayOutputStream stderr = new ByteArrayOutputStream();
        channel.setErrStream(stderr);
        try (OutputStream stdin = channel.getOutputStream()) {
            channel.connect(10000);
            stdin.write(script.getBytes(StandardCharsets.UTF_8));
            stdin.flush();
        }
        ByteArrayOutputStream stdout = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = channel.getInputStream().read(buffer)) != -1) {
            stdout.write(buffer, 0, read);
        }
        while (!channel.isClosed()) {
            Thread.sleep(100);
        }
        int exitCode = channel.getExitStatus();
        channel.disconnect();
        String output = stdout.toString(StandardCharsets.UTF_8)
                + (stderr.size() > 0 ? "\n[stderr]\n" + stderr.toString(StandardCharsets.UTF_8) : "");
        return new ExecResult(exitCode, output);
    }

    private String firstNonBlank(String first, String second) {
        return StrUtil.isNotBlank(first) ? first : second;
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private record ExecResult(int exitCode, String output) {
    }
}
