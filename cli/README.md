# thops-cli

Thops 命令行工具，用于发布任务市场插件。

## 安装

```bash
cd cli
npm install
npm link
```

## 发布插件

准备插件目录，至少包含 `meta.json`（示例见 `example/meta.json`）与插件脚本/资源文件：

```bash
export THOPS_URL=http://127.0.0.1:9100
export THOPS_TOKEN=<登录令牌>
thops-cli plugin publish ./example
```

CLI 会校验 `code`、`name`、`version` 必填，将目录打包为 zip 连同元信息上传到
`POST /thops-devops/plugin/publish`。服务端再次校验元信息完整性，并按插件编码注册或新增版本；
同一插件同一版本重复发布会被拒绝（版本不可变）。

## 元信息字段

| 字段 | 必填 | 说明 |
| --- | --- | --- |
| code | 是 | 插件编码，全局唯一 |
| name | 是 | 插件名称 |
| version | 是 | 版本号，不可重复 |
| scope | 否 | `OFFICIAL` / `THIRD_PARTY`，默认 `THIRD_PARTY` |
| category | 否 | 分类 |
| stageTypes | 否 | 适用阶段类型编码，逗号分隔，默认 `1,2,3,4,5,6` |
| description | 否 | 插件描述 |
| paramSchema | 否 | 参数 JSON Schema 字符串 |
| image | 否 | 插件镜像地址 |
| remark | 否 | 版本说明 |
