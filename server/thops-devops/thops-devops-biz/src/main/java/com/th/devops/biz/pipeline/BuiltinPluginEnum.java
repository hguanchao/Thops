package com.th.devops.biz.pipeline;

import com.th.devops.api.enums.StageTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/**
 * 内置任务插件（14 个）
 */
@Getter
@AllArgsConstructor
public enum BuiltinPluginEnum {

    GIT_CHECKOUT("git-checkout", "拉取代码", List.of(StageTypeEnum.PRECHECK),
            """
                    {"type":"object","properties":{
                      "depth":{"type":"integer","minimum":1},
                      "branch":{"type":"string"}
                    }}
                    """),

    MAVEN_BUILD("maven-build", "Maven 构建", List.of(StageTypeEnum.BUILD, StageTypeEnum.UNIT_TEST),
            """
                    {"type":"object","required":["goal"],"properties":{
                      "goal":{"type":"string"},
                      "jdk":{"type":"string"}
                    }}
                    """),

    NODE_BUILD("node-build", "Node 构建", List.of(StageTypeEnum.BUILD, StageTypeEnum.UNIT_TEST),
            """
                    {"type":"object","required":["command"],"properties":{
                      "command":{"type":"string"},
                      "nodeVersion":{"type":"string"}
                    }}
                    """),

    DOCKER_BUILD("docker-build", "Docker 构建", List.of(StageTypeEnum.ARTIFACT),
            """
                    {"type":"object","required":["image"],"properties":{
                      "dockerfile":{"type":"string"},
                      "context":{"type":"string"},
                      "image":{"type":"string"}
                    }}
                    """),

    IMAGE_PUSH("image-push", "镜像推送", List.of(StageTypeEnum.ARTIFACT),
            """
                    {"type":"object","required":["image"],"properties":{
                      "harborProject":{"type":"string"},
                      "image":{"type":"string"},
                      "tag":{"type":"string"}
                    }}
                    """),

    SONAR_SCAN("sonar-scan", "Sonar 扫描", List.of(StageTypeEnum.STATIC_SCAN),
            """
                    {"type":"object","required":["projectKey"],"properties":{
                      "projectKey":{"type":"string"},
                      "hostUrl":{"type":"string"}
                    }}
                    """),

    SEMGREP_SCAN("semgrep-scan", "Semgrep SAST", List.of(StageTypeEnum.STATIC_SCAN),
            """
                    {"type":"object","properties":{
                      "config":{"type":"string"},
                      "severity":{"type":"string"}
                    }}
                    """),

    TRIVY_SCAN("trivy-scan", "Trivy 漏洞扫描", List.of(StageTypeEnum.STATIC_SCAN, StageTypeEnum.QUALITY_GATE),
            """
                    {"type":"object","required":["target"],"properties":{
                      "target":{"type":"string","enum":["image","fs","repo"]},
                      "severity":{"type":"string"},
                      "ignoreUnfixed":{"type":"boolean"},
                      "image":{"type":"string"}
                    }}
                    """),

    COVERAGE_CHECK("coverage-check", "覆盖率门禁", List.of(StageTypeEnum.QUALITY_GATE),
            """
                    {"type":"object","required":["reportPath"],"properties":{
                      "minLine":{"type":"number","minimum":0,"maximum":100},
                      "minBranch":{"type":"number","minimum":0,"maximum":100},
                      "reportPath":{"type":"string"}
                    }}
                    """),

    SSH_DEPLOY("ssh-deploy", "SSH 部署", List.of(StageTypeEnum.DEPLOY_NON_PROD),
            """
                    {"type":"object","required":["script"],"properties":{
                      "targetId":{"type":"integer"},
                      "artifactPath":{"type":"string"},
                      "script":{"type":"string"}
                    }}
                    """),

    DOCKER_DEPLOY("docker-deploy", "Docker 部署", List.of(StageTypeEnum.DEPLOY_NON_PROD),
            """
                    {"type":"object","required":["container"],"properties":{
                      "targetId":{"type":"integer"},
                      "container":{"type":"string"},
                      "ports":{"type":"string"},
                      "env":{"type":"object"},
                      "volume":{"type":"string"}
                    }}
                    """),

    K8S_DEPLOY("k8s-deploy", "K8s 部署", List.of(StageTypeEnum.DEPLOY_NON_PROD),
            """
                    {"type":"object","required":["workload"],"properties":{
                      "targetId":{"type":"integer"},
                      "namespace":{"type":"string"},
                      "workload":{"type":"string"},
                      "container":{"type":"string"}
                    }}
                    """),

    HTTP_CHECK("http-check", "HTTP 检查", List.of(StageTypeEnum.INTEGRATION_TEST),
            """
                    {"type":"object","required":["url"],"properties":{
                      "url":{"type":"string"},
                      "expectStatus":{"type":"integer"},
                      "timeoutSeconds":{"type":"integer","minimum":1}
                    }}
                    """),

    SHELL("shell", "Shell 脚本", List.of(StageTypeEnum.INTEGRATION_TEST),
            """
                    {"type":"object","required":["script"],"properties":{
                      "script":{"type":"string"}
                    }}
                    """);

    private final String code;
    private final String name;
    private final List<StageTypeEnum> stageTypes;
    private final String schema;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static BuiltinPluginEnum of(String code) {
        for (BuiltinPluginEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
