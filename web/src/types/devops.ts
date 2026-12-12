import type { PageQuery, PageResult } from "@/types/common";

export type ID = string;

export interface PageBody extends PageQuery {
  [key: string]: unknown;
}

export type { PageResult };


export interface ProjectVO {
  id: ID;
  code: string;
  name: string;
  description?: string;
  maxConcurrency: number;
  maxArtifactMb: number;
  createTime?: string;
}

/* ---------------- M1 代码源 ---------------- */
export interface RepoVO {
  id: ID;
  name: string;
  type: number;
  url: string;
  tokenMask: string;
  defaultBranch?: string;
  remark?: string;
  createTime?: string;
}

export interface RepoTestVO {
  passed: boolean;
  defaultBranch?: string;
  latencyMs?: number;
  message?: string;
}

export interface CommitVO {
  sha: string;
  author?: string;
  date?: string;
  message?: string;
}

export interface WebhookVO {
  url: string;
  secret: string;
  verifyHint: string;
}

/* ---------------- M2 应用 ---------------- */
export interface AppVO {
  id: ID;
  projectId: ID;
  projectName?: string;
  code: string;
  name: string;
  repoId?: ID;
  repoName?: string;
  defaultBranch?: string;
  buildType: number;
  ownerId?: ID;
  description?: string;
  status: number;
  mainPipelineId?: ID;
  webhookConfigured?: boolean;
  createTime?: string;
}

export interface AppMemberVO {
  id: ID;
  appId: ID;
  userId: ID;
  role: "OWNER" | "DEV" | "RELEASE";
}

export interface AppEnvStatusVO {
  envId: ID;
  envCode?: string;
  envName?: string;
  releaseId?: ID;
  status?: number;
  deployedAt?: string;
}

export interface AppOverviewVO {
  recentRuns: RunVO[];
  lastArtifact?: ArtifactVO;
  lastRelease?: ReleaseVO;
  envStatuses: AppEnvStatusVO[];
}

/* ---------------- M3 流水线 ---------------- */
export interface TriggerRule {
  eventType: number;
  branchPattern?: string;
  pathFilter?: string;
}

export interface VariableDef {
  key: string;
  value?: string;
  secret?: boolean;
}

export interface TaskDef {
  key: string;
  plugin: string;
  with?: Record<string, unknown>;
  timeout?: number;
  continueOnFail?: boolean;
}

export interface Position {
  x: number;
  y: number;
}

export interface StageDef {
  key: string;
  name: string;
  type: number;
  executor: number;
  dependsOn: string[];
  envId?: ID;
  strategy?: number;
  continueOnFail?: boolean;
  with?: Record<string, unknown>;
  position?: Position;
  tasks: TaskDef[];
}

export interface PipelineDefinition {
  version: number;
  variables: VariableDef[];
  stages: StageDef[];
}

export interface PipelineVO {
  id: ID;
  appId: ID;
  appCode?: string;
  appName?: string;
  code: string;
  name: string;
  status: number;
  currentVersion: number;
  description?: string;
  main?: boolean;
  createTime?: string;
}

export interface PipelineDetailVO {
  id: ID;
  appId: ID;
  code: string;
  name: string;
  status: number;
  currentVersion: number;
  description?: string;
  triggers: TriggerRule[];
  definition: PipelineDefinition;
  locked: boolean;
  createTime?: string;
}

export interface PipelineVersionVO {
  id: ID;
  version: number;
  locked: number;
  remark?: string;
  createTime?: string;
}

export interface VersionCompareVO {
  left: PipelineVersionVO;
  right: PipelineVersionVO;
  diff: string[];
}

export interface PluginVO {
  code: string;
  name: string;
  stageTypes: number[];
  schema?: {
    required?: string[];
    properties?: Record<string, { type?: string; description?: string; enum?: unknown[]; minimum?: number }>;
  };
  description?: string;
}

/* ---------------- M4 运行 / M10 AI ---------------- */
export interface RunVO {
  id: ID;
  appId: ID;
  appCode?: string;
  appName?: string;
  pipelineId: ID;
  pipelineCode?: string;
  pipelineName?: string;
  version: number;
  triggerType: number;
  triggerAccount?: string;
  commitSha?: string;
  commitMessage?: string;
  branch?: string;
  envId?: ID;
  status: number;
  buildNo?: number;
  queuedAt?: string;
  startedAt?: string;
  finishedAt?: string;
  duration?: number;
  errorMsg?: string;
  createTime?: string;
}

export interface RunTaskVO {
  id: ID;
  taskKey: string;
  plugin: string;
  deployId?: ID;
  deployName?: string;
  status: number;
  exitCode?: number;
  startedAt?: string;
  finishedAt?: string;
  duration?: number;
}

export interface RunStageVO {
  id: ID;
  stageKey: string;
  stageName: string;
  stageType: number;
  executor: number;
  status: number;
  buildNo?: number;
  startedAt?: string;
  finishedAt?: string;
  duration?: number;
  errorMsg?: string;
  tasks: RunTaskVO[];
}

export interface AiAnalysisVO {
  id: ID;
  runId: ID;
  stageKey?: string;
  category: number;
  conclusion?: string;
  evidence?: string;
  suggestion?: string;
  confidence?: number;
  status: number;
  feedback?: number;
  createTime?: string;
}

export interface PrecheckReviewVO {
  id: ID;
  runId: ID;
  stageKey: string;
  source: number;
  status: number;
  severity?: string;
  summary?: string;
  findings: Array<{ file?: string; issue?: string; suggestion?: string }>;
  createTime?: string;
}

export interface RunDetailVO extends RunVO {
  stages: RunStageVO[];
  artifact?: ArtifactVO;
  aiAnalysis?: AiAnalysisVO;
  gates: GateResultVO[];
  precheck?: PrecheckReviewVO;
}

export interface RunTaskLogVO {
  taskId: ID;
  stageKey: string;
  taskKey: string;
  plugin: string;
  content: string;
  truncated: boolean;
  updateTime?: string;
}

/* ---------------- M5 制品 ---------------- */
export interface ArtifactVO {
  id: ID;
  appId: ID;
  appCode?: string;
  appName?: string;
  runId?: ID;
  registry?: string;
  image: string;
  tag: string;
  digest: string;
  size?: number;
  commitSha?: string;
  branch?: string;
  promoted: number;
  createTime?: string;
}

export interface ArtifactDetailVO extends ArtifactVO {
  sourceRun?: RunVO;
  releases: ReleaseVO[];
}

/* ---------------- M6 发布 ---------------- */
export interface ReleaseVO {
  id: ID;
  appId: ID;
  appCode?: string;
  appName?: string;
  envId: ID;
  envCode?: string;
  envName?: string;
  artifactId: ID;
  artifactTag?: string;
  type: number;
  status: number;
  strategy: number;
  deployType?: number;
  changeDesc?: string;
  operator?: ID;
  rollbackFrom?: ID;
  startedAt?: string;
  finishedAt?: string;
  duration?: number;
  errorMsg?: string;
  createTime?: string;
}

export interface ReleaseStageVO {
  id: ID;
  stageKey: string;
  stageName: string;
  status: number;
  startedAt?: string;
  finishedAt?: string;
  duration?: number;
  exitCode?: number;
  targetState?: string;
  errorMsg?: string;
  logSegment?: string;
}

export interface ReleaseDeployVO {
  id: ID;
  deployId?: ID;
  deployName: string;
  host?: string;
  port?: number;
  username?: string;
  deployParams?: string;
  scriptMode?: number;
  scriptPath?: string;
  status: number;
  exitCode?: number;
  errorMsg?: string;
  startedAt?: string;
  finishedAt?: string;
  duration?: number;
  logSegment?: string;
}

export interface ReleaseDetailVO extends ReleaseVO {
  deploys: ReleaseDeployVO[];
  stages: ReleaseStageVO[];
  approvals: ApprovalVO[];
  gates: GateResultVO[];
  artifact?: ArtifactVO;
  rollbackTo?: ID;
}

/* ---------------- M7 环境 ---------------- */
export interface ApproverConfig {
  type: "USER" | "ROLE";
  ids: ID[];
}

export interface GateThreshold {
  metric: number;
  operator: string;
  threshold: number;
  promql?: string;
  windowMinutes?: number;
}

export interface EnvVO {
  id: ID;
  appId: ID;
  code: string;
  name: string;
  type: number;
  deployType: number;
  requireApproval: number;
  releaseWindow?: string;
  approvers?: ApproverConfig[];
  gates?: GateThreshold[];
  smokeUrl?: string;
  smokeExpectStatus?: number;
  sort: number;
  status: number;
  createTime?: string;
}

export interface AppDeployVO {
  id: ID;
  envId: ID;
  deployType?: number;
  name: string;
  host?: string;
  port?: number;
  username?: string;
  credential?: Record<string, unknown>;
  deployParams: Record<string, unknown>;
  scriptMode?: number;
  scriptPath?: string;
  scriptConfigured?: boolean;
  scriptShell?: string;
  continueOnError?: number;
  createTime?: string;
}

export interface EnvVariableVO {
  id: ID;
  envId: ID;
  groupCode: string;
  key: string;
  value: string;
  secret: number;
  remark?: string;
  createTime?: string;
}

/* ---------------- M8 审批与门禁 ---------------- */
export interface ApprovalVO {
  id: ID;
  releaseId?: ID;
  runId?: ID;
  type: number;
  status: number;
  level: number;
  totalLevel: number;
  approverId?: ID;
  channel?: number;
  comment?: string;
  handleUser?: ID;
  handleTime?: string;
  expireAt?: string;
  reason?: string;
  createTime?: string;
}

export interface GateResultVO {
  id: ID;
  scope: number;
  runId?: ID;
  releaseId?: ID;
  stageKey?: string;
  taskKey?: string;
  metric: number;
  operator: string;
  threshold?: number;
  actual?: number;
  passed: number;
  source: string;
  reportUrl?: string;
  detail?: string;
  createTime?: string;
}

/* ---------------- M9 通知 ---------------- */
export interface NotifyChannelVO {
  id: ID;
  name: string;
  type: number;
  sendMode?: number;
  webhookMask?: string;
  secretConfigured?: boolean;
  configConfigured?: boolean;
  targetUser?: string;
  targetMode?: number;
  appId?: ID;
  memberRoles?: string[];
  envType?: number;
  events: number[];
  enabled: number;
  remark?: string;
  createTime?: string;
}

export interface NotifyRecordVO {
  id: ID;
  channelId: ID;
  channelType: number;
  event: number;
  payload?: string;
  status: number;
  retry: number;
  errorMsg?: string;
  sentAt?: string;
  createTime?: string;
}

/* ---------------- 规划项：RAG 知识库 ---------------- */
export interface KbDocumentVO {
  id: ID;
  title: string;
  category?: string;
  source?: string;
  enabled: number;
  chunkCount: number;
  createTime?: string;
}

export interface KbHitVO {
  documentId: ID;
  title?: string;
  chunkIndex: number;
  content: string;
}

export interface KbAnswerVO {
  answer: string;
  source: number;
  hits: KbHitVO[];
  documentIds: ID[];
}

/* ---------------- 规划项：测试管理 ---------------- */
export interface TestCaseVO {
  id: ID;
  appId: ID;
  code: string;
  name: string;
  type: number;
  priority: number;
  preCondition?: string;
  steps?: string;
  expected?: string;
  status: number;
  lastResult?: number;
  lastExecutedAt?: string;
}

export interface TestExecutionVO {
  id: ID;
  caseId: ID;
  caseName?: string;
  runId?: ID;
  result: number;
  actual?: string;
  executor?: ID;
  executedAt: string;
  duration?: number;
}

/* ---------------- M12 任务市场 ---------------- */
export interface PluginMarketVO {
  id: ID;
  code: string;
  name: string;
  scope: string;
  official: number;
  status: number;
  category: string;
  stageTypes?: string;
  description?: string;
  rating: number;
  usageCount: number;
  latestVersion?: string;
}

export interface PluginVersionVO {
  id: ID;
  version: string;
  paramSchema?: string;
  image?: string;
  remark?: string;
  createTime?: string;
}

export interface PluginDetailVO extends PluginMarketVO {
  versions: PluginVersionVO[];
  projectIds: ID[];
}

export interface PluginGrantVO {
  id: ID;
  pluginId: ID;
  projectId: ID;
  projectName?: string;
}

/* ---------------- M11 审计与统计 ---------------- */
export interface AuditVO {
  id: ID;
  userId?: ID;
  userAccount?: string;
  action: string;
  target: string;
  targetId?: string;
  beforeValue?: string;
  afterValue?: string;
  ip?: string;
  createTime?: string;
}

export interface StatVO {
  statDate: string;
  appId: ID;
  total: number;
  success: number;
  avgDuration: number;
  p95Duration: number;
  releaseTotal: number;
  releaseFail: number;
  rollback: number;
  avgReleaseDuration: number;
  successRate: number;
  releaseFailRate: number;
}

export interface DoraPointVO {
  date: string;
  deployFrequency: number;
  leadTimeHours: number;
  changeFailureRate: number;
  recoveryHours: number;
}

export interface DoraAppVO {
  appId: ID;
  appName?: string;
  deployFrequency: number;
  leadTimeHours: number;
  changeFailureRate: number;
  recoveryHours: number;
}

export interface DoraVO {
  deployFrequency: number;
  leadTimeHours: number;
  changeFailureRate: number;
  recoveryHours: number;
  trend: DoraPointVO[];
  recoveryP50Hours?: number;
  recoveryP95Hours?: number;
  leadTimeP95Hours?: number;
  grade?: string;
  apps?: DoraAppVO[];
}

export interface AiStatVO {
  total: number;
  useful: number;
  useless: number;
  adoptionRate: number;
  categories: Record<string, number>;
}

export interface TraceVO {
  release: ReleaseVO;
  artifact?: ArtifactVO;
  run?: RunVO;
  triggerAccount?: string;
  commitSha?: string;
  approvals: ApprovalVO[];
}
