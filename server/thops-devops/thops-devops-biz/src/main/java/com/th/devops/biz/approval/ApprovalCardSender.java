package com.th.devops.biz.approval;

import com.th.common.core.utils.CryptoUtil;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.Approval;
import com.th.devops.api.entity.Artifact;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.Release;
import com.th.devops.api.entity.Run;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.ArtifactMapper;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.ReleaseMapper;
import com.th.devops.biz.mapper.RunMapper;
import com.th.devops.biz.service.INotifyService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;

/**
 * 审批卡片构建与投递，实际发送由通知 outbox 统一重试和记录
 */
@Component
@RequiredArgsConstructor
public class ApprovalCardSender {

    private final INotifyService notifyService;
    private final DevopsProperties properties;
    private final ReleaseMapper releaseMapper;
    private final RunMapper runMapper;
    private final AppMapper appMapper;
    private final AppEnvMapper appEnvMapper;
    private final ArtifactMapper artifactMapper;

    /**
     * 投递审批卡片，失败不影响审批单
     *
     * @param approval 审批单
     */
    @Async("devopsTaskExecutor")
    public void send(Approval approval) {
        String appName = "-";
        String envName = "-";
        Integer envType = null;
        String artifactTag = "-";
        String initiator = "-";
        if (approval.getReleaseId() != null) {
            Release release = releaseMapper.selectById(approval.getReleaseId());
            if (release != null) {
                App app = appMapper.selectById(release.getAppId());
                appName = app == null ? "-" : app.getName();
                AppEnv env = appEnvMapper.selectById(release.getEnvId());
                envName = env == null ? "-" : env.getName();
                envType = env == null ? null : env.getType();
                Artifact artifact = artifactMapper.selectById(release.getArtifactId());
                artifactTag = artifact == null ? "-" : artifact.getTag();
                initiator = release.getOperator() == null ? "-" : String.valueOf(release.getOperator());
            }
        } else if (approval.getRunId() != null) {
            Run run = runMapper.selectById(approval.getRunId());
            if (run != null) {
                App app = appMapper.selectById(run.getAppId());
                appName = app == null ? "-" : app.getName();
                initiator = run.getTriggerAccount() == null ? "-" : run.getTriggerAccount();
                if (approval.getEnvId() != null) {
                    AppEnv env = appEnvMapper.selectById(approval.getEnvId());
                    envName = env == null ? "-" : env.getName();
                    envType = env == null ? null : env.getType();
                }
            }
        }
        String expire = approval.getExpireAt() == null ? "-"
                : new SimpleDateFormat("yyyy-MM-dd HH:mm").format(approval.getExpireAt());
        String wecomApproveUrl = callbackUrl("wecom", approval, "approve");
        String wecomRejectUrl = callbackUrl("wecom", approval, "reject");
        String dingApproveUrl = callbackUrl("dingtalk", approval, "approve");
        String dingRejectUrl = callbackUrl("dingtalk", approval, "reject");
        String wecomContent = "### 审批待处理\n"
                + "> 应用：" + appName + "\n"
                + "> 制品：" + artifactTag + "\n"
                + "> 环境：" + envName + "\n"
                + "> 发起人：" + initiator + "\n"
                + "> 超时：" + expire + "\n\n"
                + "[✅ 同意](" + wecomApproveUrl + ")  [❌ 拒绝](" + wecomRejectUrl + ")";
        String dingText = "### 审批待处理\n"
                + "> 应用：" + appName + "\n"
                + "> 制品：" + artifactTag + "\n"
                + "> 环境：" + envName + "\n"
                + "> 发起人：" + initiator + "\n"
                + "> 超时：" + expire;
        notifyService.dispatchApproval(approval, envType, wecomContent, dingText,
                wecomApproveUrl, wecomRejectUrl, dingApproveUrl, dingRejectUrl);
    }

    private String callbackUrl(String channel, Approval approval, String action) {
        Long approverId = approval.getApproverId();
        String payload = approval.getId() + ":" + action + (approverId == null ? "" : ":" + approverId);
        String sign = CryptoUtil.hmacSha256Hex(payload, properties.getCallbackSecret());
        return properties.getGatewayBaseUrl() + "/thops-devops/api/approval/callback/" + channel
                + "?approvalId=" + approval.getId() + "&action=" + action
                + (approverId == null ? "" : "&userId=" + approverId) + "&sign=" + sign;
    }
}
