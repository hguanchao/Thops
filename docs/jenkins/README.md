# Jenkins 共享库接入（Thops 一期）

平台侧已生成 job 模板 `server/thops-devops/thops-devops-biz/src/main/resources/jenkins/thopsPipeline.xml`，参数为：

| 参数 | 说明 |
| --- | --- |
| `RUN_ID` | 平台运行 id，回调幂等键 |
| `STAGE_KEY` | 阶段标识 |
| `APP_CODE` / `PIPELINE_CODE` | 用于日志定位与 job 命名 |
| `BRANCH` / `COMMIT_SHA` | 构建代码版本 |
| `GIT_URL` | 应用绑定的代码源仓库地址 |
| `GIT_CREDENTIALS_ID` | 平台自动同步的 Jenkins 凭据 id，私有仓库拉代码使用 |
| `TASKS` | 阶段内任务参数 JSON（插件编码 + with + timeout + continueOnFail） |
| `CALLBACK_URL` | 阶段回调地址，默认 `{gateway}/thops-devops/api/callback/stage` |

## 落地步骤

1. 新建 Shared Library 仓库，目录结构：
   ```
   vars/thopsPipeline.groovy
   ```
   把本目录的 `vars/thopsPipeline.groovy` 放进去，Jenkins 全局配置里登记该库，名称 `thops-shared-library`。
2. 新增 Secret text 凭据 `thops-callback-secret`，值与平台 `thops.devops.callback-secret` 一致。
3. 安装插件：Workflow、Pipeline Utility Steps、HTTP Request、Credentials Binding、Docker Pipeline。
4. 平台保存流水线后会自动创建/更新 job `{appCode}-{pipelineCode}`；也可在 Jenkins 手工执行一次确认参数。
5. 构建机需要具备：`mvn`、`node/npm`、`docker`、`sonar-scanner`（或 Maven sonar 插件）、`semgrep`、`trivy`。

## 回调约定

- 阶段结果：`POST /api/callback/stage`，body 含 `runId/stageKey/buildNo/status/exitCode/startedAt/finishedAt/logTail`。
- 门禁结果：`POST /api/callback/gate`，body 含 `runId/stageKey/taskKey/metric/actual/threshold/operator/passed/source/reportUrl`；平台会按 `actual/threshold/operator` 重算，不信任脚本传入的 `passed`。
- 制品登记：`POST /api/callback/artifact`，body 含 `runId/image/tag/digest/size/registry/commitSha/branch`，`digest` 必填。
- 三个回调共用 `X-Thops-Timestamp` 与 `X-Thops-Signature = hex(HMAC-SHA256(secret, timestamp + "." + rawBody))`，时间戳偏移超过 300s 拒绝。
