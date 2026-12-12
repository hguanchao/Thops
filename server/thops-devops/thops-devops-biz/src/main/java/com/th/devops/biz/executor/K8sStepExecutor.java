package com.th.devops.biz.executor;

import com.th.common.core.utils.StrUtil;
import com.th.devops.api.enums.ReleaseStrategyEnum;
import com.th.devops.biz.util.KubeConfigUtil;
import com.th.devops.biz.util.ProcessUtil;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * K8s 部署：kubectl set image + rollout status
 */
@Component
public class K8sStepExecutor implements StepExecutor {

    @Override
    public boolean support(String plugin) {
        return "k8s-deploy".equals(plugin);
    }

    @Override
    public StepResult execute(StepContext context) {
        String namespace = firstNonBlank(str(context.getTaskParams().get("namespace")),
                str(context.getDeployParams().get("namespace")));
        String workload = firstNonBlank(str(context.getTaskParams().get("workload")),
                str(context.getDeployParams().get("workload")));
        String container = firstNonBlank(str(context.getTaskParams().get("container")),
                str(context.getDeployParams().get("container")));
        if (StrUtil.isBlank(workload) || StrUtil.isBlank(container)) {
            return StepResult.fail(1, "K8s 部署缺少 workload 或 container", null);
        }
        if (StrUtil.isBlank(context.getImage()) || StrUtil.isBlank(context.getTag())) {
            return StepResult.fail(1, "K8s 部署缺少镜像信息", null);
        }
        Path kubeconfig = null;
        try {
            kubeconfig = KubeConfigUtil.write(context.getTargetConfig());
            String workloadRef = workload.contains("/") ? workload : "deployment/" + workload;
            String image = context.getImage() + ":" + context.getTag();
            List<String> setImage = new ArrayList<>(List.of("kubectl"));
            if (kubeconfig != null) {
                setImage.add("--kubeconfig");
                setImage.add(kubeconfig.toString());
            }
            setImage.addAll(List.of("set", "image", workloadRef, container + "=" + image));
            if (StrUtil.isNotBlank(namespace)) {
                setImage.add("-n");
                setImage.add(namespace);
            }
            StringBuilder log = new StringBuilder();
            StepResult setResult = run(context, setImage, log);
            if (!setResult.isSuccess()) {
                return setResult;
            }
            if (ReleaseStrategyEnum.RESTART.getCode().equals(context.getStrategy())) {
                List<String> restart = new ArrayList<>(List.of("kubectl"));
                if (kubeconfig != null) {
                    restart.add("--kubeconfig");
                    restart.add(kubeconfig.toString());
                }
                restart.addAll(List.of("rollout", "restart", workloadRef));
                if (StrUtil.isNotBlank(namespace)) {
                    restart.add("-n");
                    restart.add(namespace);
                }
                StepResult restartResult = run(context, restart, log);
                if (!restartResult.isSuccess()) {
                    return restartResult;
                }
            }
            List<String> rollout = new ArrayList<>(List.of("kubectl"));
            if (kubeconfig != null) {
                rollout.add("--kubeconfig");
                rollout.add(kubeconfig.toString());
            }
            rollout.addAll(List.of("rollout", "status", workloadRef, "--timeout=300s"));
            if (StrUtil.isNotBlank(namespace)) {
                rollout.add("-n");
                rollout.add(namespace);
            }
            return run(context, rollout, log);
        } catch (Exception e) {
            return StepResult.fail(1, "K8s 部署失败：" + e.getMessage(), null);
        } finally {
            if (kubeconfig != null) {
                try {
                    Files.deleteIfExists(kubeconfig);
                } catch (Exception ignored) {
                    // 临时文件清理失败不影响结果
                }
            }
        }
    }

    private StepResult run(StepContext context, List<String> command, StringBuilder log) {
        try {
            context.log("[K8s] " + String.join(" ", command));
            ProcessUtil.Result result = ProcessUtil.run(command, null, 360);
            log.append(result.output());
            if (!result.success()) {
                return StepResult.fail(result.exitCode(), "kubectl 失败，退出码 " + result.exitCode(), log.toString());
            }
            return StepResult.success(log.toString());
        } catch (Exception e) {
            return StepResult.fail(1, "kubectl 执行失败：" + e.getMessage(), log.toString());
        }
    }

    private String firstNonBlank(String first, String second) {
        return StrUtil.isNotBlank(first) ? first : second;
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
