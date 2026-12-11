package com.th.devops.biz.executor;

import com.th.common.core.utils.StrUtil;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * HTTP 冒烟检查
 */
@Component
public class HttpCheckStepExecutor implements StepExecutor {

    @Override
    public boolean support(String plugin) {
        return "http-check".equals(plugin);
    }

    @Override
    public StepResult execute(StepContext context) {
        String url = str(context.getTaskParams().get("url"));
        if (StrUtil.isBlank(url)) {
            return StepResult.fail(1, "冒烟检查缺少 url", null);
        }
        int expectStatus = context.getTaskParams().get("expectStatus") == null ? 200
                : Integer.parseInt(str(context.getTaskParams().get("expectStatus")));
        int timeout = context.getTaskParams().get("timeoutSeconds") == null ? 10
                : Integer.parseInt(str(context.getTaskParams().get("timeoutSeconds")));
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(timeout)).build();
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(timeout)).GET().build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            String log = "GET " + url + " -> " + response.statusCode();
            context.log("[HTTP] " + log);
            if (response.statusCode() != expectStatus) {
                return StepResult.fail(1, "冒烟检查失败，期望 " + expectStatus + " 实际 " + response.statusCode(), log);
            }
            return StepResult.success(log);
        } catch (Exception e) {
            return StepResult.fail(1, "冒烟检查失败：" + e.getMessage(), null);
        }
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
