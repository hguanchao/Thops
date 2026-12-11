package com.th.devops.biz.approval;

import com.th.common.core.utils.CryptoUtil;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.Approval;
import com.th.devops.api.entity.Artifact;
import com.th.devops.api.entity.Env;
import com.th.devops.api.entity.Release;
import com.th.devops.api.entity.Run;
import com.th.devops.api.enums.NotifyTypeEnum;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.ArtifactMapper;
import com.th.devops.biz.mapper.EnvMapper;
import com.th.devops.biz.mapper.ReleaseMapper;
import com.th.devops.biz.mapper.RunMapper;
import com.th.devops.biz.notify.DingTalkClient;
import com.th.devops.biz.notify.WecomClient;
import com.th.devops.biz.service.INotifyChannelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Map;

/**
 * 审批卡片推送（企微 + 钉钉）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApprovalCardSender {

    private final INotifyChannelService channelService;
    private final CipherTemplate cipherTemplate;
    private final WecomClient wecomClient;
    private final DingTalkClient dingTalkClient;
    private final DevopsProperties properties;
    private final ReleaseMapper releaseMapper;
    private final RunMapper runMapper;
    private final AppMapper appMapper;
    private final EnvMapper envMapper;
    private final ArtifactMapper artifactMapper;

    /**
     * 发送审批卡片，失败只记日志，不影响审批单
     *
     * @param approval 审批单
     */
    @Async("devopsTaskExecutor")
    public void send(Approval approval) {
        String appName = "-";
        String envName = "-";
        String artifactTag = "-";
        String initiator = "-";
        if (approval.getReleaseId() != null) {
            Release release = releaseMapper.selectById(approval.getReleaseId());
            if (release != null) {
                App app = appMapper.selectById(release.getAppId());
                appName = app == null ? "-" : app.getName();
                Env env = envMapper.selectById(release.getEnvId());
                envName = env == null ? "-" : env.getName();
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
            }
        }
        String expire = approval.getExpireAt() == null ? "-"
                : new SimpleDateFormat("yyyy-MM-dd HH:mm").format(approval.getExpireAt());
        for (var channel : channelService.listEnabled()) {
            if (StrUtil.isNotBlank(channel.getEvents())
                    && java.util.Arrays.stream(channel.getEvents().split(","))
                    .map(String::trim).noneMatch("4"::equals)) {
                // 未订阅「审批待处理」的渠道不推送审批卡片
                continue;
            }
            try {
                String webhook = cipherTemplate.decrypt(channel.getWebhookCipher());
                String secret = cipherTemplate.decrypt(channel.getSecretCipher());
                if (StrUtil.isBlank(webhook)) {
                    continue;
                }
                String approveUrl = callbackUrl("wecom", approval, "approve");
                String rejectUrl = callbackUrl("wecom", approval, "reject");
                if (NotifyTypeEnum.WECOM.getCode().equals(channel.getType())) {
                    String content = "### 审批待处理\n"
                            + "> 应用：" + appName + "\n"
                            + "> 制品：" + artifactTag + "\n"
                            + "> 环境：" + envName + "\n"
                            + "> 发起人：" + initiator + "\n"
                            + "> 超时：" + expire + "\n\n"
                            + "[✅ 同意](" + approveUrl + ")  [❌ 拒绝](" + rejectUrl + ")";
                    wecomClient.sendMarkdown(webhook, secret, content);
                } else {
                    String dingApproveUrl = callbackUrl("dingtalk", approval, "approve");
                    String dingRejectUrl = callbackUrl("dingtalk", approval, "reject");
                    String text = "### 审批待处理\n"
                            + "> 应用：" + appName + "\n"
                            + "> 制品：" + artifactTag + "\n"
                            + "> 环境：" + envName + "\n"
                            + "> 发起人：" + initiator + "\n"
                            + "> 超时：" + expire;
                    dingTalkClient.sendActionCard(webhook, secret, "Thops 审批待处理", text,
                            List.of(Map.of("title", "同意", "actionURL", dingApproveUrl),
                                    Map.of("title", "拒绝", "actionURL", dingRejectUrl)));
                }
            } catch (Exception e) {
                log.warn("Send approval card failed, approvalId={}, channel={}",
                        approval.getId(), channel.getId(), e);
            }
        }
    }

    private String callbackUrl(String channel, com.th.devops.api.entity.Approval approval, String action) {
        Long approverId = approval.getApproverId();
        String payload = approval.getId() + ":" + action + (approverId == null ? "" : ":" + approverId);
        String sign = CryptoUtil.hmacSha256Hex(payload, properties.getCallbackSecret());
        return properties.getGatewayBaseUrl() + "/thops-devops/api/approval/callback/" + channel
                + "?approvalId=" + approval.getId() + "&action=" + action
                + (approverId == null ? "" : "&userId=" + approverId) + "&sign=" + sign;
    }
}
