package com.th.devops.biz.jenkins;

import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.StrUtil;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.constant.DevopsError;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;
import tools.jackson.databind.JsonNode;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Jenkins 执行器客户端
 *
 * <p>平台只负责下发 job 与查询状态，构建、日志与并发由 Jenkins 处理。
 */
@Slf4j
@Component
public class JenkinsClient {

    private final DevopsProperties properties;
    private final RestClient client;

    public JenkinsClient(DevopsProperties properties) {
        this.properties = properties;
        this.client = com.th.devops.biz.util.HttpClientFactory.create(
                properties.getJenkins().getTimeoutSeconds());
    }

    /**
     * 判断 job 是否存在
     *
     * @param jobName job 名
     * @return 是否存在
     */
    public boolean exists(String jobName) {
        try {
            client.get().uri(jobUrl(jobName)).retrieve().body(String.class);
            return true;
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 404) {
                return false;
            }
            throw jenkinsError("查询job失败", e);
        } catch (Exception e) {
            throw jenkinsError("连接Jenkins失败", e);
        }
    }

    /**
     * 创建或更新 job
     *
     * @param jobName    job 名
     * @param configXml  job 配置
     */
    public void createOrUpdate(String jobName, String configXml) {
        try {
            if (exists(jobName)) {
                client.post().uri(jobBase() + "/job/" + encode(jobName) + "/config.xml")
                        .headers(this::auth)
                        .contentType(MediaType.APPLICATION_XML)
                        .body(configXml)
                        .retrieve().toBodilessEntity();
                return;
            }
            String url = UriComponentsBuilder.fromUriString(jobBase() + "/createItem")
                    .queryParam("name", jobName).build(true).toUriString();
            client.post().uri(url)
                    .headers(this::auth)
                    .contentType(MediaType.APPLICATION_XML)
                    .body(configXml)
                    .retrieve().toBodilessEntity();
        } catch (RestClientResponseException e) {
            throw jenkinsError("同步Jenkins job失败，HTTP " + e.getStatusCode().value(), e);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw jenkinsError("同步Jenkins job失败", e);
        }
    }

    /**
     * 触发构建并尽量取回构建号
     *
     * @param jobName job 名
     * @param params  参数
     * @return 构建号，未取到返回 0
     */
    public int trigger(String jobName, Map<String, String> params) {
        try {
            UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(
                    jobUrl(jobName) + "/buildWithParameters");
            params.forEach(builder::queryParam);
            URI uri = builder.build().encode().toUri();
            ResponseEntity<Void> response = client.post().uri(uri)
                    .headers(this::auth)
                    .retrieve().toBodilessEntity();
            return resolveBuildNumber(response.getHeaders().getLocation());
        } catch (RestClientResponseException e) {
            throw jenkinsError("触发Jenkins构建失败，HTTP " + e.getStatusCode().value(), e);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw jenkinsError("触发Jenkins构建失败", e);
        }
    }

    /**
     * 查询构建状态
     *
     * @param jobName job 名
     * @param buildNo 构建号
     * @return result / building / timestamp / duration
     */
    public JsonNode buildInfo(String jobName, int buildNo) {
        try {
            String body = client.get().uri(jobUrl(jobName) + "/" + buildNo + "/api/json?tree=result,building,timestamp,duration")
                    .headers(this::auth)
                    .retrieve().body(String.class);
            return body == null ? null : JsonUtil.readTree(body);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 404) {
                return null;
            }
            throw jenkinsError("查询构建状态失败，HTTP " + e.getStatusCode().value(), e);
        } catch (Exception e) {
            throw jenkinsError("查询构建状态失败", e);
        }
    }

    /**
     * 创建或更新代码源凭据，供 git 步骤按 ID 使用
     *
     * @param credentialId 凭据id
     * @param username     用户名，Token 模式固定 oauth2
     * @param password     AccessToken
     */
    public void upsertCredential(String credentialId, String username, String password) {
        String xml = """
                <com.cloudbees.plugins.credentials.impl.UsernamePasswordCredentialsImpl>
                  <scope>GLOBAL</scope>
                  <id>%s</id>
                  <description>Thops repository credential</description>
                  <username>%s</username>
                  <password>%s</password>
                </com.cloudbees.plugins.credentials.impl.UsernamePasswordCredentialsImpl>
                """.formatted(xmlEscape(credentialId), xmlEscape(username), xmlEscape(password));
        String base = jobBase() + "/credentials/store/system/domain/_";
        String credentialPath = base + "/credential/" + encode(credentialId);
        try {
            boolean exists;
            try {
                client.get().uri(credentialPath + "/api/json")
                        .headers(this::auth).retrieve().toBodilessEntity();
                exists = true;
            } catch (RestClientResponseException e) {
                if (e.getStatusCode().value() != 404) {
                    throw e;
                }
                exists = false;
            }
            String url = exists ? credentialPath + "/config.xml" : base + "/createCredentials";
            client.post().uri(url)
                    .headers(this::auth)
                    .contentType(MediaType.APPLICATION_XML)
                    .body(xml)
                    .retrieve().toBodilessEntity();
        } catch (RestClientResponseException e) {
            throw jenkinsError("同步Jenkins代码源凭据失败，HTTP " + e.getStatusCode().value(), e);
        } catch (Exception e) {
            throw jenkinsError("同步Jenkins代码源凭据失败", e);
        }
    }

    private String xmlEscape(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;");
    }

    /**
     * 完整控制台日志
     *
     * @param jobName job 名
     * @param buildNo 构建号
     * @return 日志
     */
    public String consoleText(String jobName, int buildNo) {
        try {
            return client.get().uri(jobUrl(jobName) + "/" + buildNo + "/consoleText")
                    .headers(this::auth)
                    .retrieve().body(String.class);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 中止构建
     *
     * @param jobName job 名
     * @param buildNo 构建号
     */
    public void abort(String jobName, int buildNo) {
        try {
            client.post().uri(jobUrl(jobName) + "/" + buildNo + "/stop")
                    .headers(this::auth)
                    .retrieve().toBodilessEntity();
        } catch (RestClientResponseException e) {
            // 构建已结束时 404 视为中止成功
            if (e.getStatusCode().value() != 404) {
                log.warn("Abort Jenkins build failed, job={}, buildNo={}, status={}",
                        jobName, buildNo, e.getStatusCode().value());
            }
        } catch (Exception e) {
            log.warn("Abort Jenkins build failed, job={}, buildNo={}", jobName, buildNo, e);
        }
    }

    /**
     * job 名：{appCode}-{pipelineCode}
     *
     * @param appCode      应用编码
     * @param pipelineCode 流水线编码
     * @return job 名
     */
    public String jobName(String appCode, String pipelineCode) {
        return appCode + "-" + pipelineCode;
    }

    private String jobBase() {
        return properties.getJenkins().getUrl().replaceAll("/+$", "");
    }

    private String jobUrl(String jobName) {
        return jobBase() + "/job/" + encode(jobName);
    }

    private String encode(String value) {
        return UriUtils.encodePathSegment(value, StandardCharsets.UTF_8);
    }

    private void auth(HttpHeaders headers) {
        String token = properties.getJenkins().getToken();
        headers.setBasicAuth(properties.getJenkins().getUsername(), StrUtil.isBlank(token) ? "" : token);
    }

    private int resolveBuildNumber(URI queueLocation) {
        if (queueLocation == null) {
            return 0;
        }
        String url = queueLocation.toString().replaceAll("/+$", "");
        for (int i = 0; i < 60; i++) {
            try {
                String body = client.get().uri(url + "/api/json?tree=executable[number],cancelled")
                        .headers(this::auth).retrieve().body(String.class);
                JsonNode node = body == null ? null : JsonUtil.readTree(body);
                if (node != null) {
                    JsonNode number = node.path("executable").path("number");
                    if (number.isNumber()) {
                        return number.intValue();
                    }
                    if (node.path("cancelled").isBoolean() && node.path("cancelled").booleanValue()) {
                        return 0;
                    }
                }
            } catch (Exception e) {
                log.debug("Resolve Jenkins queue build number failed, retry", e);
            }
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return 0;
            }
        }
        return 0;
    }

    private ServiceException jenkinsError(String message, Exception cause) {
        log.error(message, cause);
        return new ServiceException(DevopsError.JENKINS, message);
    }
}
