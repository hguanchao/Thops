export interface StatusMeta {
  text: string;
  color: string;
}

export const RUN_STATUS: Record<number, StatusMeta> = {
  0: { text: "排队中", color: "default" },
  1: { text: "运行中", color: "processing" },
  2: { text: "成功", color: "success" },
  3: { text: "失败", color: "error" },
  4: { text: "已取消", color: "default" },
  5: { text: "等待审批", color: "warning" },
};

export const STAGE_STATUS: Record<number, StatusMeta> = {
  0: { text: "未开始", color: "default" },
  1: { text: "运行中", color: "processing" },
  2: { text: "成功", color: "success" },
  3: { text: "失败", color: "error" },
  4: { text: "已跳过", color: "default" },
  5: { text: "已取消", color: "default" },
};

export const RELEASE_STATUS: Record<number, StatusMeta> = {
  0: { text: "草稿", color: "default" },
  1: { text: "待审批", color: "warning" },
  2: { text: "审批通过", color: "processing" },
  3: { text: "部署中", color: "processing" },
  4: { text: "已部署", color: "success" },
  5: { text: "失败", color: "error" },
  6: { text: "已回滚", color: "purple" },
  7: { text: "已拒绝", color: "error" },
  8: { text: "已过期", color: "default" },
  9: { text: "已取消", color: "default" },
};

export const RELEASE_STRATEGY: Record<number, string> = {
  1: "滚动",
  2: "重启",
  3: "蓝绿",
  4: "灰度",
};

export const APPROVAL_STATUS: Record<number, StatusMeta> = {
  0: { text: "待处理", color: "warning" },
  1: { text: "通过", color: "success" },
  2: { text: "拒绝", color: "error" },
  3: { text: "过期", color: "default" },
};

export const APP_STATUS: Record<number, StatusMeta> = {
  0: { text: "停用", color: "default" },
  1: { text: "启用", color: "success" },
  2: { text: "归档", color: "default" },
};

export const TRIGGER_TYPE: Record<number, string> = {
  1: "Push",
  2: "MR",
  3: "手动",
  4: "Tag",
};

export const STAGE_TYPE: Record<number, string> = {
  1: "预检",
  2: "构建",
  3: "单元测试",
  4: "静态扫描",
  5: "质量门禁",
  6: "制品入库",
  7: "部署非生产",
  8: "集成测试",
  9: "准入",
  10: "生产发布",
};

export const EXECUTOR_TYPE: Record<number, string> = {
  1: "JENKINS",
  2: "PLATFORM",
};

export const ENV_TYPE: Record<number, string> = {
  1: "开发",
  2: "预发",
  3: "生产",
};

export const TARGET_TYPE: Record<number, string> = {
  1: "SSH",
  2: "DOCKER",
  3: "K8S",
};

export const BUILD_TYPE: Record<number, string> = {
  1: "Maven",
  2: "Node",
  3: "Dockerfile",
};

export const APPROVAL_TYPE: Record<number, string> = {
  1: "发布审批",
  2: "门禁豁免",
  3: "流水线审批",
};

export const AI_CATEGORY: Record<number, string> = {
  1: "代码编译错误",
  2: "依赖缺失",
  3: "单元测试失败",
  4: "质量门禁未通过",
  5: "镜像构建或推送失败",
  6: "部署失败",
  7: "环境或配置问题",
  8: "资源不足",
  9: "其他",
};

export const AI_STATUS: Record<number, StatusMeta> = {
  0: { text: "待分析", color: "default" },
  1: { text: "已完成", color: "success" },
  2: { text: "已跳过", color: "warning" },
  3: { text: "失败", color: "error" },
};

export const GATE_METRIC: Record<number, string> = {
  1: "代码覆盖率",
  2: "分支覆盖率",
  3: "质量评级",
  4: "严重漏洞数",
  5: "高危漏洞数",
  6: "SAST问题数",
  7: "冒烟检查",
  8: "错误率",
  9: "P95延迟",
  10: "成功率",
};

export const NOTIFY_TYPE: Record<number, string> = {
  1: "企业微信",
  2: "钉钉",
};

export const NOTIFY_EVENT: Record<number, string> = {
  1: "运行开始",
  2: "运行成功",
  3: "运行失败",
  4: "审批待处理",
  5: "审批结果",
  6: "发布成功",
  7: "发布失败",
  8: "回滚建议",
};

export const NOTIFY_STATUS: Record<number, StatusMeta> = {
  0: { text: "待发送", color: "default" },
  1: { text: "成功", color: "success" },
  2: { text: "失败", color: "error" },
};

export const MEMBER_ROLE: Record<string, string> = {
  OWNER: "负责人",
  DEV: "开发",
  RELEASE: "发布经理",
};
