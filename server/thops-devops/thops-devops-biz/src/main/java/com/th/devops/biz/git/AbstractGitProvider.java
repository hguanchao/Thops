package com.th.devops.biz.git;

import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.JsonUtil;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.constant.DevopsError;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

import java.util.HashMap;
import java.util.Map;

/**
 * 代码源 HTTP 公共实现
 */
public abstract class AbstractGitProvider implements GitProvider {

    protected final RestClient client;

    protected AbstractGitProvider(DevopsProperties properties) {
        this.client = com.th.devops.biz.util.HttpClientFactory.create(properties.getGit().getTimeoutSeconds());
    }

    /**
     * 鉴权头
     *
     * @param token AccessToken
     * @return 请求头
     */
    protected abstract Map<String, String> authHeaders(String token);

    /**
     * GET 并解析 JSON
     *
     * @param url     地址
     * @param headers 请求头
     * @return JSON
     */
    protected JsonNode getJson(String url, Map<String, String> headers) {
        try {
            String body = client.get().uri(url).headers(httpHeaders -> headers.forEach(httpHeaders::set))
                    .retrieve().body(String.class);
            return body == null ? null : JsonUtil.readTree(body);
        } catch (RestClientResponseException e) {
            // 不回显请求头与 Token，只给出状态码与来源描述
            throw new ServiceException(DevopsError.REPO_CONNECT,
                    "代码源访问失败，HTTP " + e.getStatusCode().value());
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException(DevopsError.REPO_CONNECT, "代码源访问失败：" + e.getMessage());
        }
    }

    protected Map<String, String> headers(String token) {
        Map<String, String> headers = new HashMap<>(authHeaders(token));
        headers.put("Accept", "application/json");
        return headers;
    }

    protected String text(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode value = node.path(field);
        return value.isString() ? value.stringValue() : null;
    }

    protected String nestedText(JsonNode node, String parent, String field) {
        if (node == null) {
            return null;
        }
        JsonNode value = node.path(parent).path(field);
        return value.isString() ? value.stringValue() : null;
    }
}
