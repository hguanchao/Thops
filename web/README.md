# Thops Web

研发效能平台前端，React 19 + TypeScript + Vite + Ant Design 6 + React Flow 13。

## 技术栈（版本已锁定，不用 ^ 浮动）

| 层 | 选型 | 版本 |
| --- | --- | --- |
| 框架 | React | 19.3.1 |
| 语言 | TypeScript | 7.0.2 |
| 构建 | Vite | 8.4.1 |
| 组件库 | Ant Design | 6.7.2 |
| 编排画布 | @xyflow/react（React Flow） | 13.0.3 |
| 服务端数据 | @tanstack/react-query | 5.108.4 |
| 客户端状态 | zustand | 5.1.0 |
| 路由 | react-router-dom | 7.18.7 |
| 请求 | axios | 1.22.0 |
| 图标 | lucide-react | 1.86.0 |
| 脚本编辑 | CodeMirror 6（@uiw/react-codemirror） | 4.25.14 |
| 测试 | vitest | 5.1.2 |

选型理由：

- **Ant Design 6**：表格、表单、弹窗、分页全内置，权限页/配置页不用自造控件。
- **React Flow 13**：流水线编排是核心交互，节点即 stage、连线即依赖，直接用它的状态管理即可。
- **TanStack Query + Zustand 分工**：接口数据归 Query（缓存、失效重取），登录态与 UI 状态归 Zustand，不互相污染。
- **CodeMirror 6**：step 里的 shell / JSON 脚本编辑器，比 textarea 多高亮与补全。
- 不引 ESLint/Prettier 配置模板：`tsc --noEmit` 已经卡住类型，格式交给编辑器，保持最小。

## 命令

```bash
npm install
npm run dev        # 5173，代理 /thops-* 到网关 9100
npm run typecheck  # tsc --noEmit
npm run build      # typecheck + vite build
npm run test       # vitest
```

## 目录职责

```
src/
├── api/         # 请求封装：request.ts 统一 axios，其余按域分文件
├── types/       # 镜像后端契约（VO/DTO/Query），字段一一对应
├── pages/       # 页面，一个目录一个页面
├── layouts/     # 应用外壳
├── components/  # 通用组件
├── hooks/       # 复用逻辑
├── stores/      # 全局状态（zustand）
├── router/      # 路由表
├── styles/      # tokens.css（设计变量）+ base.css（全局样式）
└── utils/       # 工具函数
```

## 接口约定

- 网关按路径前缀路由，前缀即服务名：`/thops-auth`、`/thops-system`，业务服务后续是 `/thops`。
- 统一响应体 `{ code, data, msg }`，`code === 200` 为成功，其余由 `request.ts` 抛 `ApiError`。
- 登录：`GET /thops-auth/1/captcha` 取图形码（按 IP 存 Redis），`POST /thops-auth/login` 带 `Captcha-Code` 头。
- 令牌放 `localStorage` 的 `thops-token`，请求头 `Authorization: Bearer <token>`。

## 当前进度

已有：登录页（图形验证码）、应用外壳、工作台、流水线编排画布（React Flow 示例，可加节点、可连线）、403 页。

待接：后端业务模块（应用 / 流水线 / 运行 / 发布 / 制品 / 环境 / 审批 / 通知）。菜单目前是前端静态表，等 `sys_menu` 数据落地后改成后端下发。
