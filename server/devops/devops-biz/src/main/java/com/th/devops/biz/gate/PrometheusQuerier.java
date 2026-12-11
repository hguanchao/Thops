package com.th.devops.biz.gate;

import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.StrUtil;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.util.HttpClientFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;

/**
 * Prometheus 即时查询
 */
@Slf4j
@Component
public class PrometheusQuerier {

    private final DevopsProperties properties;
    private final RestClient client = HttpClientFactory.create(10);

    public PrometheusQuerier(DevopsProperties properties) {
        this.properties = properties;
    }

    /**
     * 执行 PromQL
     *
     * @param promql 查询语句
     * @return 数值，无结果返回 null
     */
    public BigDecimal query(String promql) {
        if (StrUtil.isBlank(promql) || StrUtil.isBlank(properties.getGate().getPrometheusUrl())) {
            return null;
        }
        try {
            String url = properties.getGate().getPrometheusUrl().replaceAll("/+$", "")
                    + "/api/v1/query?query=" + java.net.URLEncoder.encode(promql, java.nio.charset.StandardCharsets.UTF_8);
            String body = client.get().uri(url).retrieve().body(String.class);
            JsonNode root = body == null ? null : JsonUtil.readTree(body);
            if (root == null) {
                return null;
            }
            JsonNode result = root.path("data").path("result");
            if (!result.isArray() || result.isEmpty()) {
                return null;
            }
            JsonNode value = result.get(0).path("value");
            if (value.isArray() && value.size() > 1 && value.get(1).isString()) {
                return new BigDecimal(value.get(1).stringValue());
            }
            return null;
        } catch (Exception e) {
            log.warn("Prometheus query failed, promql={}", promql, e);
            return null;
        }
    }
}
