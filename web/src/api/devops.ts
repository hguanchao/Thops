import { download, downloadGet, get, post } from "@/api/request";
import type { PageResult } from "@/types/common";
import type {
  ID,
  AiAnalysisVO,
  KbAnswerVO,
  KbDocumentVO,
  AppEnvVO,
  AppMemberVO,
  AppOverviewVO,
  AppVO,
  ApprovalVO,
  ArtifactDetailVO,
  ArtifactVO,
  AiStatVO,
  AuditVO,
  CommitVO,
  DeployTargetVO,
  DoraVO,
  EnvVO,
  EnvVariableVO,
  GateResultVO,
  NotifyChannelVO,
  NotifyRecordVO,
  PipelineDefinition,
  PipelineDetailVO,
  PipelineVO,
  PipelineVersionVO,
  PluginVO,
  PluginDetailVO,
  PluginGrantVO,
  PluginMarketVO,
  ProjectVO,
  ReleaseDetailVO,
  ReleaseVO,
  RepoTestVO,
  RepoVO,
  RunDetailVO,
  RunTaskLogVO,
  RunVO,
  StatVO,
  TestCaseVO,
  TestExecutionVO,
  TraceVO,
  VersionCompareVO,
  WebhookVO,
} from "@/types/devops";

const BASE = "/thops-devops";

/** 后端 Long 统一序列化为字符串，分页元数据在前端归一为 number */
function page<T>(payload: PageResult<T>): PageResult<T> {
  return {
    ...payload,
    current: Number(payload.current ?? 1),
    size: Number(payload.size ?? 10),
    total: Number(payload.total ?? 0),
    pages: Number(payload.pages ?? 0),
  };
}

/* ---------------- 项目 ---------------- */
export function pageProjects(body: Record<string, unknown>): Promise<PageResult<ProjectVO>> {
  return post<PageResult<ProjectVO>>(`${BASE}/project/pageList`, body).then(page);
}

export function listProjects(): Promise<ProjectVO[]> {
  return get(`${BASE}/project/list`);
}

export function saveProject(body: Record<string, unknown>): Promise<string> {
  return post(`${BASE}/project/save`, body);
}

export function deleteProjects(ids: string[]): Promise<string> {
  return post(`${BASE}/project/deleted`, ids);
}

/* ---------------- M1 代码源 ---------------- */
export function pageRepos(body: Record<string, unknown>): Promise<PageResult<RepoVO>> {
  return post<PageResult<RepoVO>>(`${BASE}/repo/pageList`, body).then(page);
}

export function saveRepo(body: object): Promise<string> {
  return post(`${BASE}/repo/save`, body);
}

export function deleteRepos(ids: string[]): Promise<string> {
  return post(`${BASE}/repo/deleted`, ids);
}

export function testRepo(body: object): Promise<RepoTestVO> {
  return post(`${BASE}/repo/test`, body);
}

export function appBranches(appId: string): Promise<string[]> {
  return get(`${BASE}/appRepo/branches`, { appId });
}

export function appCommits(appId: string, branch?: string): Promise<CommitVO[]> {
  return get(`${BASE}/appRepo/commits`, { appId, branch });
}

export function bindRepo(appId: string, repoId?: string): Promise<string> {
  return post(`${BASE}/appRepo/bind`, { appId, repoId });
}

export function generateWebhook(appId: string): Promise<WebhookVO> {
  return post(`${BASE}/appRepo/webhook`, undefined, { appId });
}

/* ---------------- M2 应用 ---------------- */
export function pageApps(body: Record<string, unknown>): Promise<PageResult<AppVO>> {
  return post<PageResult<AppVO>>(`${BASE}/app/pageList`, body).then(page);
}

export function saveApp(body: object): Promise<string> {
  return post(`${BASE}/app/save`, body);
}

export function deleteApps(ids: string[]): Promise<string> {
  return post(`${BASE}/app/deleted`, ids);
}

export function archiveApp(id: string): Promise<string> {
  return post(`${BASE}/app/archive`, undefined, { id });
}

export function triggerApp(body: Record<string, unknown>): Promise<string> {
  return post(`${BASE}/app/trigger`, body);
}

export function appOverview(id: string): Promise<AppOverviewVO> {
  return get(`${BASE}/app/overview`, { id });
}

export function appDetail(id: string): Promise<AppVO> {
  return get(`${BASE}/app/detail`, { id });
}

export function appMembers(appId: string): Promise<AppMemberVO[]> {
  return get(`${BASE}/app/member/list`, { appId });
}

export function saveAppMember(body: Record<string, unknown>): Promise<string> {
  return post(`${BASE}/app/member/save`, body);
}

export function deleteAppMembers(ids: string[]): Promise<string> {
  return post(`${BASE}/app/member/deleted`, ids);
}

export function setMainPipeline(appId: string, pipelineId?: string): Promise<string> {
  return post(`${BASE}/app/mainPipeline`, undefined, { appId, pipelineId });
}

/* ---------------- M3 流水线 ---------------- */
export function pagePipelines(body: Record<string, unknown>): Promise<PageResult<PipelineVO>> {
  return post<PageResult<PipelineVO>>(`${BASE}/pipeline/pageList`, body).then(page);
}

export function savePipeline(body: Record<string, unknown>): Promise<string> {
  return post(`${BASE}/pipeline/save`, body);
}

export function pipelineDetail(id: string): Promise<PipelineDetailVO> {
  return get(`${BASE}/pipeline/detail`, { id });
}

export function pipelineVersionDetail(pipelineId: string, version: number): Promise<PipelineDetailVO> {
  return get(`${BASE}/pipeline/version/detail`, { pipelineId, version });
}

export function deletePipelines(ids: string[]): Promise<string> {
  return post(`${BASE}/pipeline/deleted`, ids);
}

export function previewPipeline(body: Record<string, unknown>): Promise<PipelineDefinition> {
  return post(`${BASE}/pipeline/preview`, body);
}

export function pipelinePlugins(pipelineId?: ID): Promise<PluginVO[]> {
  return get(`${BASE}/pipeline/plugins`, pipelineId ? { pipelineId } : undefined);
}

export function pipelineVersions(pipelineId: string): Promise<PipelineVersionVO[]> {
  return get(`${BASE}/pipeline/version/list`, { pipelineId });
}

export function compareVersions(pipelineId: string, left: number, right: number): Promise<VersionCompareVO> {
  return get(`${BASE}/pipeline/version/compare`, { pipelineId, left, right });
}

export function rollbackVersion(pipelineId: string, version: number): Promise<number> {
  return post(`${BASE}/pipeline/version/rollback`, undefined, { pipelineId, version });
}

export function lockVersion(pipelineId: string, version: number, locked: number): Promise<string> {
  return post(`${BASE}/pipeline/version/lock`, undefined, { pipelineId, version, locked });
}

/* ---------------- M4 运行 ---------------- */
export function pageRuns(body: Record<string, unknown>): Promise<PageResult<RunVO>> {
  return post<PageResult<RunVO>>(`${BASE}/run/pageList`, body).then(page);
}

export function runDetail(id: string): Promise<RunDetailVO> {
  return get(`${BASE}/run/detail`, { id });
}

export function runLogs(runId: string, stageKey?: string): Promise<RunTaskLogVO[]> {
  return get(`${BASE}/run/log`, { runId, stageKey });
}

export function downloadRunLogs(runId: string, stageKey?: string): Promise<Blob> {
  return downloadGet(`${BASE}/run/log/download`, { runId, stageKey });
}

export function cancelRun(id: string): Promise<string> {
  return post(`${BASE}/run/cancel`, undefined, { id });
}

/* ---------------- M5 制品 ---------------- */
export function pageArtifacts(body: Record<string, unknown>): Promise<PageResult<ArtifactVO>> {
  return post<PageResult<ArtifactVO>>(`${BASE}/artifact/pageList`, body).then(page);
}

export function artifactDetail(id: string): Promise<ArtifactDetailVO> {
  return get(`${BASE}/artifact/detail`, { id });
}

export function promoteArtifact(id: string): Promise<string> {
  return post(`${BASE}/artifact/promote`, undefined, { id });
}

export function deleteArtifacts(ids: string[]): Promise<string> {
  return post(`${BASE}/artifact/deleted`, ids);
}

/* ---------------- M6 发布 ---------------- */
export function pageReleases(body: Record<string, unknown>): Promise<PageResult<ReleaseVO>> {
  return post<PageResult<ReleaseVO>>(`${BASE}/release/pageList`, body).then(page);
}

export function submitRelease(body: Record<string, unknown>): Promise<string> {
  return post(`${BASE}/release/submit`, body);
}

export function releaseDetail(id: string): Promise<ReleaseDetailVO> {
  return get(`${BASE}/release/detail`, { id });
}

export function approveRelease(approvalId: string, comment?: string): Promise<string> {
  return post(`${BASE}/release/approve`, undefined, { approvalId, comment });
}

export function rejectRelease(approvalId: string, comment?: string): Promise<string> {
  return post(`${BASE}/release/reject`, undefined, { approvalId, comment });
}

export function rollbackRelease(id: string, comment?: string): Promise<string> {
  return post(`${BASE}/release/rollback/${id}`, { comment });
}

export function cancelRelease(id: string): Promise<string> {
  return post(`${BASE}/release/cancel`, undefined, { id });
}

/* ---------------- 规划项：RAG 知识库 ---------------- */
export function pageKbDocuments(body: Record<string, unknown>): Promise<PageResult<KbDocumentVO>> {
  return post<PageResult<KbDocumentVO>>(`${BASE}/kb/pageList`, body).then(page);
}

export function listKbDocuments(): Promise<KbDocumentVO[]> {
  return get(`${BASE}/kb/list`);
}

export function saveKbDocument(body: Record<string, unknown>): Promise<string> {
  return post(`${BASE}/kb/save`, body);
}

export function deleteKbDocuments(ids: ID[]): Promise<string> {
  return post(`${BASE}/kb/deleted`, ids);
}

export function askKb(body: Record<string, unknown>): Promise<KbAnswerVO> {
  return post(`${BASE}/kb/ask`, body);
}

/* ---------------- 规划项：测试管理 ---------------- */
export function pageTestCases(body: Record<string, unknown>): Promise<PageResult<TestCaseVO>> {
  return post<PageResult<TestCaseVO>>(`${BASE}/test/case/pageList`, body).then(page);
}

export function listTestCases(appId?: ID): Promise<TestCaseVO[]> {
  return get(`${BASE}/test/case/list`, appId ? { appId } : undefined);
}

export function saveTestCase(body: Record<string, unknown>): Promise<string> {
  return post(`${BASE}/test/case/save`, body);
}

export function deleteTestCases(ids: ID[]): Promise<string> {
  return post(`${BASE}/test/case/deleted`, ids);
}

export function executeTest(body: Record<string, unknown>): Promise<ID> {
  return post(`${BASE}/test/execute`, body);
}

export function pageTestExecutions(body: Record<string, unknown>): Promise<PageResult<TestExecutionVO>> {
  return post<PageResult<TestExecutionVO>>(`${BASE}/test/execution/pageList`, body).then(page);
}

/* ---------------- M12 任务市场 ---------------- */
export function pagePlugins(body: Record<string, unknown>): Promise<PageResult<PluginMarketVO>> {
  return post<PageResult<PluginMarketVO>>(`${BASE}/plugin/pageList`, body).then(page);
}

export function pluginDetail(id: ID): Promise<PluginDetailVO> {
  return get(`${BASE}/plugin/detail`, { id });
}

export function pluginGrants(pluginId: ID): Promise<PluginGrantVO[]> {
  return get(`${BASE}/plugin/grants`, { pluginId });
}

export function savePlugin(body: Record<string, unknown>): Promise<string> {
  return post(`${BASE}/plugin/save`, body);
}

export function offlinePlugin(id: ID): Promise<string> {
  return post(`${BASE}/plugin/offline`, undefined, { id });
}

export function ratePlugin(id: ID, rating: number): Promise<string> {
  return post(`${BASE}/plugin/rate`, undefined, { id, rating });
}

export function addPluginVersion(body: Record<string, unknown>): Promise<ID> {
  return post(`${BASE}/plugin/version`, body);
}

export function grantPlugin(body: Record<string, unknown>): Promise<string> {
  return post(`${BASE}/plugin/grant`, body);
}

export function revokePlugin(id: ID): Promise<string> {
  return post(`${BASE}/plugin/revoke`, undefined, { id });
}

/* ---------------- M7 环境 ---------------- */
export function pageEnvs(body: Record<string, unknown>): Promise<PageResult<EnvVO>> {
  return post<PageResult<EnvVO>>(`${BASE}/env/pageList`, body).then(page);
}

export function listEnvs(): Promise<EnvVO[]> {
  return get(`${BASE}/env/list`);
}

export function saveEnv(body: Record<string, unknown>): Promise<string> {
  return post(`${BASE}/env/save`, body);
}

export function deleteEnvs(ids: string[]): Promise<string> {
  return post(`${BASE}/env/deleted`, ids);
}

export function pageDeployTargets(body: Record<string, unknown>): Promise<PageResult<DeployTargetVO>> {
  return post<PageResult<DeployTargetVO>>(`${BASE}/deployTarget/pageList`, body).then(page);
}

export function saveDeployTarget(body: Record<string, unknown>): Promise<string> {
  return post(`${BASE}/deployTarget/save`, body);
}

export function deleteDeployTargets(ids: string[]): Promise<string> {
  return post(`${BASE}/deployTarget/deleted`, ids);
}

export function testDeployTarget(id: string): Promise<{ passed: boolean; message?: string; latencyMs?: number }> {
  return post(`${BASE}/deployTarget/test`, undefined, { id });
}

export function pageEnvVariables(body: Record<string, unknown>): Promise<PageResult<EnvVariableVO>> {
  return post<PageResult<EnvVariableVO>>(`${BASE}/envVar/pageList`, body).then(page);
}

export function saveEnvVariable(body: Record<string, unknown>): Promise<string> {
  return post(`${BASE}/envVar/save`, body);
}

export function deleteEnvVariables(ids: string[]): Promise<string> {
  return post(`${BASE}/envVar/deleted`, ids);
}

export function pageAppEnvs(body: Record<string, unknown>): Promise<PageResult<AppEnvVO>> {
  return post<PageResult<AppEnvVO>>(`${BASE}/appEnv/pageList`, body).then(page);
}

export function saveAppEnv(body: Record<string, unknown>): Promise<string> {
  return post(`${BASE}/appEnv/save`, body);
}

export function deleteAppEnvs(ids: string[]): Promise<string> {
  return post(`${BASE}/appEnv/deleted`, ids);
}

/* ---------------- M8 审批与门禁 ---------------- */
export function pageApprovals(body: Record<string, unknown>): Promise<PageResult<ApprovalVO>> {
  return post<PageResult<ApprovalVO>>(`${BASE}/approval/pageList`, body).then(page);
}

export function handleApproval(body: Record<string, unknown>): Promise<string> {
  return post(`${BASE}/approval/handle`, body);
}

export function pageGates(body: Record<string, unknown>): Promise<PageResult<GateResultVO>> {
  return post<PageResult<GateResultVO>>(`${BASE}/gate/pageList`, body).then(page);
}

export function exemptGate(body: Record<string, unknown>): Promise<string> {
  return post(`${BASE}/gate/exempt`, body);
}

/* ---------------- M9 通知 ---------------- */
export function pageNotifyRecords(body: Record<string, unknown>): Promise<PageResult<NotifyRecordVO>> {
  return post<PageResult<NotifyRecordVO>>(`${BASE}/notify/pageList`, body).then(page);
}

export function resendNotify(id: string): Promise<string> {
  return post(`${BASE}/notify/resend`, undefined, { id });
}

export function listNotifyChannels(): Promise<NotifyChannelVO[]> {
  return get(`${BASE}/notify/channel/pageList`);
}

export function saveNotifyChannel(body: Record<string, unknown>): Promise<string> {
  return post(`${BASE}/notify/channel/save`, body);
}

export function deleteNotifyChannels(ids: string[]): Promise<string> {
  return post(`${BASE}/notify/channel/deleted`, ids);
}

/* ---------------- M10 AI ---------------- */
export function analyzeRun(runId: string): Promise<AiAnalysisVO> {
  return post(`${BASE}/ai/analyze`, { runId });
}

export function feedbackAi(id: string, feedback: number): Promise<string> {
  return post(`${BASE}/ai/feedback`, { id, feedback });
}

/* ---------------- M11 审计与统计 ---------------- */
export function pageAudit(body: Record<string, unknown>): Promise<PageResult<AuditVO>> {
  return post<PageResult<AuditVO>>(`${BASE}/insight/audit`, body).then(page);
}

export function statList(body: Record<string, unknown>): Promise<StatVO[]> {
  return post(`${BASE}/insight/stat`, body);
}

export function doraMetrics(body: Record<string, unknown>): Promise<DoraVO> {
  return post(`${BASE}/insight/dora`, body);
}

export function aiStat(): Promise<AiStatVO> {
  return get(`${BASE}/insight/ai`);
}

export function traceRelease(releaseId: string): Promise<TraceVO> {
  return get(`${BASE}/insight/trace/${releaseId}`);
}

export function exportAudit(body: Record<string, unknown>): Promise<Blob> {
  return download(`${BASE}/insight/export/audit`, body);
}

export function exportStat(body: Record<string, unknown>): Promise<Blob> {
  return download(`${BASE}/insight/export/stat`, body);
}
