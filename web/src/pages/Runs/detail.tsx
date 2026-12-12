import { useCallback, useEffect, useState } from "react";
import { App, Alert, Button, Card, Descriptions, Empty, Popconfirm, Space, Spin, Table, Tag, Timeline } from "antd";
import { ArrowLeft, Brain, Download, RefreshCw, ThumbsDown, ThumbsUp, XCircle } from "lucide-react";
import { Link, useParams } from "react-router-dom";
import { analyzeRun, cancelRun, downloadRunLogs, feedbackAi, runDetail, runLogs } from "@/api/devops";
import { notifyError } from "@/api/request";
import StatusTag from "@/components/StatusTag";
import { AI_CATEGORY, AI_STATUS, GATE_METRIC, RUN_STATUS, STAGE_STATUS, TRIGGER_TYPE } from "@/constants/devops";
import { usePermission } from "@/hooks/usePermission";
import type { RunDetailVO, RunTaskLogVO } from "@/types/devops";
import { formatDuration, saveBlob } from "@/utils/format";

export default function RunDetailPage() {
  const { id = "" } = useParams();
  const { message } = App.useApp();
  const { can } = usePermission();
  const [detail, setDetail] = useState<RunDetailVO>();
  const [logs, setLogs] = useState<RunTaskLogVO[]>([]);
  const [stageKey, setStageKey] = useState<string>();
  const [loadingLogs, setLoadingLogs] = useState(false);
  const [analyzing, setAnalyzing] = useState(false);

  const load = useCallback(async () => {
    if (!id) return;
    try {
      const data = await runDetail(id);
      setDetail(data);
      setStageKey((current) => current ?? data.stages?.find((stage) => stage.status === 1)?.stageKey ?? data.stages?.[0]?.stageKey);
    } catch (error) {
      notifyError(error);
    }
  }, [id]);

  const loadLogs = useCallback(async () => {
    if (!id || !stageKey) return;
    setLoadingLogs(true);
    try {
      setLogs(await runLogs(id, stageKey));
    } catch {
      // 运行中日志可能尚未写入，静默等待下一次轮询
    } finally {
      setLoadingLogs(false);
    }
  }, [id, stageKey]);

  const downloadLog = async () => {
    if (!id) return;
    try {
      saveBlob(await downloadRunLogs(id, stageKey), `run-${id}.log`);
    } catch (error) {
      notifyError(error);
    }
  };

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    void loadLogs();
  }, [loadLogs]);

  useEffect(() => {
    if (!detail) return;
    if ([0, 1, 5].includes(detail.status)) {
      const timer = setInterval(() => {
        void load();
        void loadLogs();
      }, 3000);
      return () => clearInterval(timer);
    }
    return undefined;
  }, [detail, load, loadLogs]);

  const cancel = async () => {
    try {
      await cancelRun(id);
      message.success("已取消");
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const analyze = async () => {
    setAnalyzing(true);
    try {
      await analyzeRun(id);
      message.success("归因已刷新");
      await load();
    } catch (error) {
      notifyError(error);
    } finally {
      setAnalyzing(false);
    }
  };

  const feedback = async (value: number) => {
    if (!detail?.aiAnalysis) return;
    try {
      await feedbackAi(detail.aiAnalysis.id, value);
      message.success("感谢反馈");
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const analysis = detail?.aiAnalysis;
  const canFeedback = analysis && analysis.status === 1;

  return (
    <>
      <Space style={{ marginBottom: 8 }}>
        <Link to="/runs">
          <Button size="small" type="text" icon={<ArrowLeft size={14} />}>
            返回运行列表
          </Button>
        </Link>
      </Space>
      <h2 className="page-title">
        运行 #{id} {detail && <StatusTag map={RUN_STATUS} value={detail.status} />}
      </h2>
      <p className="page-desc">阶段耗时、任务退出码、日志与 AI 失败归因。</p>

      {detail && (
        <Card style={{ marginBottom: 16 }}>
          <Descriptions column={4} size="small">
            <Descriptions.Item label="应用">{detail.appName ?? detail.appCode}</Descriptions.Item>
            <Descriptions.Item label="流水线">{detail.pipelineName ?? detail.pipelineCode}</Descriptions.Item>
            <Descriptions.Item label="分支">{detail.branch ?? "-"}</Descriptions.Item>
            <Descriptions.Item label="commit">{detail.commitSha?.slice(0, 12) ?? "-"}</Descriptions.Item>
            <Descriptions.Item label="触发方式">{TRIGGER_TYPE[detail.triggerType]}</Descriptions.Item>
            <Descriptions.Item label="触发人">{detail.triggerAccount ?? "-"}</Descriptions.Item>
            <Descriptions.Item label="耗时">{formatDuration(detail.duration)}</Descriptions.Item>
            <Descriptions.Item label="制品">
              {detail.artifact ? (
                <Link to={`/artifacts?appId=${detail.appId}`}>{detail.artifact.tag}</Link>
              ) : (
                "-"
              )}
            </Descriptions.Item>
          </Descriptions>
          {detail.errorMsg && <Alert style={{ marginTop: 12 }} type="error" message={detail.errorMsg} />}
          {detail.status === 5 && (
            <Alert
              style={{ marginTop: 12 }}
              type="warning"
              message={<Link to={`/approvals?runId=${detail.id}`}>运行等待审批，前往处理</Link>}
            />
          )}
          <Space style={{ marginTop: 12 }}>
            {can("thops:run:cancel") && [0, 1, 5].includes(detail.status) && (
              <Popconfirm title="取消该运行？" onConfirm={() => void cancel()}>
                <Button danger icon={<XCircle size={14} />}>
                  取消运行
                </Button>
              </Popconfirm>
            )}
            {detail.status === 3 && can("thops:ai:analyze") && (
              <Button icon={<Brain size={14} />} loading={analyzing} onClick={() => void analyze()}>
                重新归因
              </Button>
            )}
          </Space>
        </Card>
      )}

      {detail?.precheck && (
        <Card
          size="small"
          title="预检审查"
          style={{ marginBottom: 16 }}
          extra={
            <Space>
              <Tag color={detail.precheck.source === 1 ? "blue" : "default"}>
                {detail.precheck.source === 1 ? "AI" : "内置兜底"}
              </Tag>
              <Tag color={detail.precheck.status === 1 ? "success" : "error"}>
                {detail.precheck.status === 1 ? "通过" : "未通过"}
              </Tag>
              {detail.precheck.severity && <Tag>{detail.precheck.severity}</Tag>}
            </Space>
          }
        >
          <Alert
            type={detail.precheck.status === 1 ? "success" : "error"}
            message={detail.precheck.summary ?? "-"}
            showIcon
            style={{ marginBottom: detail.precheck.findings.length > 0 ? 12 : 0 }}
          />
          {detail.precheck.findings.length > 0 && (
            <Table
              size="small"
              rowKey={(row) => `${row.file}-${row.issue}`}
              pagination={false}
              dataSource={detail.precheck.findings}
              columns={[
                { title: "位置", dataIndex: "file", width: 180 },
                { title: "问题", dataIndex: "issue" },
                { title: "建议", dataIndex: "suggestion" },
              ]}
            />
          )}
        </Card>
      )}

      <div className="run-layout">
        <Card size="small" title="阶段时间线" className="run-stages">
          {!detail?.stages?.length ? (
            <Empty description="暂无阶段" />
          ) : (
            <Timeline
              items={detail.stages.map((stage) => ({
                color:
                  stage.status === 2 ? "green" : stage.status === 3 ? "red" : stage.status === 1 ? "blue" : "gray",
                children: (
                  <div
                    className={`stage-line ${stageKey === stage.stageKey ? "stage-line-active" : ""}`}
                    onClick={() => setStageKey(stage.stageKey)}
                  >
                    <Space>
                      <strong>{stage.stageName}</strong>
                      <Tag>{stage.executor === 1 ? "JENKINS" : "PLATFORM"}</Tag>
                      <StatusTag map={STAGE_STATUS} value={stage.status} />
                      <span style={{ color: "var(--th-text-muted)", fontSize: 12 }}>
                        {formatDuration(stage.duration)}
                      </span>
                    </Space>
                    {stage.errorMsg && (
                      <div style={{ color: "#b91c1c", fontSize: 12, marginTop: 4 }}>{stage.errorMsg}</div>
                    )}
                    <div style={{ marginTop: 4, display: "flex", gap: 8, flexWrap: "wrap" }}>
                      {stage.tasks?.map((task) => (
                        <Tag key={task.id} color={task.status === 3 ? "red" : task.status === 2 ? "green" : "default"}>
                          {task.deployName ? `${task.deployName} · ${task.plugin}` : `${task.taskKey} · ${task.plugin}`}
                          {task.exitCode !== undefined && task.exitCode !== null ? ` · exit ${task.exitCode}` : ""}
                        </Tag>
                      ))}
                    </div>
                  </div>
                ),
              }))}
            />
          )}
        </Card>

        <Card
          size="small"
          title={`日志 · ${stageKey ?? "-"}`}
          className="run-logs"
          extra={
            <Space size={8}>
              <Button size="small" icon={<Download size={14} />} onClick={() => void downloadLog()}>
                下载
              </Button>
              <Button size="small" icon={<RefreshCw size={14} />} loading={loadingLogs} onClick={() => void loadLogs()}>
                刷新
              </Button>
            </Space>
          }
        >
          <Spin spinning={loadingLogs}>
            {logs.length === 0 ? (
              <Empty description="暂无日志" />
            ) : (
              <pre className="log-view">{logs.map((item) => item.content).join("\n")}</pre>
            )}
          </Spin>
        </Card>
      </div>

      {detail?.gates && detail.gates.length > 0 && (
        <Card size="small" title="构建期门禁" style={{ marginTop: 16 }}>
          <Table
            size="small"
            rowKey="id"
            pagination={false}
            dataSource={detail.gates}
            columns={[
              { title: "阶段", dataIndex: "stageKey", width: 120 },
              { title: "指标", dataIndex: "metric", render: (value: number) => GATE_METRIC[value] ?? value },
              { title: "实际值", dataIndex: "actual", width: 100 },
              { title: "阈值", width: 120, render: (_, row) => `${row.operator} ${row.threshold ?? "-"}` },
              {
                title: "结果",
                width: 90,
                render: (_, row) => (row.passed === 1 ? <Tag color="success">通过</Tag> : <Tag color="error">未通过</Tag>),
              },              {
                title: "报告",
                width: 90,
                render: (_, row) => (row.reportUrl ? <a href={row.reportUrl} target="_blank" rel="noreferrer">查看</a> : "-"),
              },
            ]}
          />
        </Card>
      )}

      {detail?.status === 3 && (
        <Card
          size="small"
          title={
            <Space>
              <Brain size={16} />
              AI 失败归因
              {analysis && <StatusTag map={AI_STATUS} value={analysis.status} />}
            </Space>
          }
          style={{ marginTop: 16 }}
        >
          {!analysis ? (
            <Empty description="归因尚未生成，可点击上方「重新归因」" />
          ) : analysis.status === 2 ? (
            <Alert type="warning" message="归因未执行" description={analysis.conclusion ?? "模型不可用，运行状态不受影响。"} />
          ) : (
            <>
              <Descriptions column={2} size="small">
                <Descriptions.Item label="根因分类">{AI_CATEGORY[analysis.category] ?? analysis.category}</Descriptions.Item>
                <Descriptions.Item label="置信度">{analysis.confidence ?? "-"}</Descriptions.Item>
              </Descriptions>
              <p><strong>结论：</strong>{analysis.conclusion}</p>
              <p><strong>证据：</strong>{analysis.evidence ?? "-"}</p>
              <p><strong>建议：</strong>{analysis.suggestion ?? "-"}</p>
              <Space>
                {canFeedback && (
                  <>
                    <Button
                      size="small"
                      icon={<ThumbsUp size={14} />}
                      type={analysis.feedback === 1 ? "primary" : "default"}
                      onClick={() => void feedback(1)}
                    >
                      有用
                    </Button>
                    <Button
                      size="small"
                      icon={<ThumbsDown size={14} />}
                      type={analysis.feedback === 2 ? "primary" : "default"}
                      onClick={() => void feedback(2)}
                    >
                      无用
                    </Button>
                  </>
                )}
              </Space>
            </>
          )}
        </Card>
      )}
    </>
  );
}
