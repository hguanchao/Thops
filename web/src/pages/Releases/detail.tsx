import { useCallback, useEffect, useState } from "react";
import {
  App,
  Alert,
  Button,
  Card,
  Descriptions,
  Empty,
  Form,
  Input,
  Modal,
  Select,
  Space,
  Table,
  Timeline,
} from "antd";
import { ArrowLeft, RotateCcw, ShieldCheck, XCircle } from "lucide-react";
import { Link, useNavigate, useParams } from "react-router-dom";
import {
  approveRelease,
  cancelRelease,
  exemptGate,
  rejectRelease,
  releaseDetail,
  rollbackRelease,
  traceRelease,
} from "@/api/devops";
import { notifyError } from "@/api/request";
import StatusTag from "@/components/StatusTag";
import { APPROVAL_STATUS, APPROVAL_TYPE, DEPLOY_TYPE, GATE_METRIC, RELEASE_STATUS, RELEASE_STRATEGY, STAGE_STATUS } from "@/constants/devops";
import { usePermission } from "@/hooks/usePermission";
import type { ApprovalVO, GateResultVO, ReleaseDeployVO, ReleaseDetailVO } from "@/types/devops";

export default function ReleaseDetailPage() {
  const { id = "" } = useParams();
  const navigate = useNavigate();
  const { message } = App.useApp();
  const { can } = usePermission();
  const [detail, setDetail] = useState<ReleaseDetailVO>();
  const [approval, setApproval] = useState<ApprovalVO>();
  const [approvalAction, setApprovalAction] = useState<"approve" | "reject">("approve");
  const [approvalOpen, setApprovalOpen] = useState(false);
  const [comment, setComment] = useState("");
  const [exemptOpen, setExemptOpen] = useState(false);
  const [exemptForm] = Form.useForm();

  const load = useCallback(async () => {
    if (!id) return;
    try {
      setDetail(await releaseDetail(id));
    } catch (error) {
      notifyError(error);
    }
  }, [id]);

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    if (!detail) return;
    if ([1, 2, 3].includes(detail.status)) {
      const timer = setInterval(() => void load(), 3000);
      return () => clearInterval(timer);
    }
    return undefined;
  }, [detail, load]);

  const pending = detail?.approvals?.find((item) => item.status === 0);

  const openApproval = (target: ApprovalVO, action: "approve" | "reject") => {
    setApproval(target);
    setApprovalAction(action);
    setComment("");
    setApprovalOpen(true);
  };

  const doApproval = async () => {
    if (!approval) return;
    try {
      if (approvalAction === "approve") {
        await approveRelease(approval.id, comment);
        message.success("已通过");
      } else {
        await rejectRelease(approval.id, comment);
        message.success("已拒绝");
      }
      setApprovalOpen(false);
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const rollback = async () => {
    try {
      const newId = await rollbackRelease(id, "人工确认回滚");
      message.success("回滚发布单已创建");
      navigate(`/releases/${newId}`);
    } catch (error) {
      notifyError(error);
    }
  };

  const cancel = async () => {
    try {
      await cancelRelease(id);
      message.success("已取消");
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const submitExempt = async () => {
    const values = await exemptForm.validateFields();
    try {
      await exemptGate({ releaseId: id, metric: values.metric, reason: values.reason });
      message.success("豁免申请已提交，等待审批");
      setExemptOpen(false);
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const showTrace = async () => {
    try {
      const trace = await traceRelease(id);
      Modal.info({
        title: "发布追溯链",
        width: 700,
        content: (
          <Space direction="vertical" style={{ width: "100%" }}>
            <div>发布单：#{trace.release.id}</div>
            <div>制品：{trace.artifact?.tag ?? "-"}</div>
            <div>运行：{trace.run ? `#${trace.run.id}` : "-"}</div>
            <div>触发人：{trace.triggerAccount ?? "-"}</div>
            <div>commit：{trace.commitSha ?? "-"}</div>
            <div>
              审批记录：
              {trace.approvals.length === 0
                ? "无"
                : trace.approvals
                    .map((item) => `L${item.level} 审批人#${item.approverId ?? "-"} 处理人#${item.handleUser ?? "-"}`)
                    .join("；")}
            </div>
          </Space>
        ),
      });
    } catch (error) {
      notifyError(error);
    }
  };

  const gates: GateResultVO[] = detail?.gates ?? [];

  return (
    <>
      <Space style={{ marginBottom: 8 }}>
        <Link to="/releases">
          <Button size="small" type="text" icon={<ArrowLeft size={14} />}>
            返回发布列表
          </Button>
        </Link>
      </Space>
      <h2 className="page-title">
        发布单 #{id} {detail && <StatusTag map={RELEASE_STATUS} value={detail.status} />}
      </h2>
      <p className="page-desc">审批、部署、门禁与回滚关系在同一页呈现。</p>

      {detail && (
        <Card style={{ marginBottom: 16 }}>
          <Descriptions column={4} size="small">
            <Descriptions.Item label="应用">{detail.appName ?? detail.appCode}</Descriptions.Item>
            <Descriptions.Item label="环境">{detail.envName ?? detail.envCode}</Descriptions.Item>
            <Descriptions.Item label="制品">{detail.artifactTag ?? "-"}</Descriptions.Item>
            <Descriptions.Item label="类型">{detail.type === 2 ? "回滚" : "发布"}</Descriptions.Item>
            <Descriptions.Item label="策略">
              {RELEASE_STRATEGY[detail.strategy] ?? "滚动"}
              {detail.strategy === 3 && "（保留 blue 实例可回滚）"}
              {detail.strategy === 4 && "（灰度批次由部署参数 canaryBatch 控制）"}
            </Descriptions.Item>
            <Descriptions.Item label="部署方式">{DEPLOY_TYPE[detail.deployType ?? 0] ?? "-"}</Descriptions.Item>
            <Descriptions.Item label="发起人">{detail.operator ?? "-"}</Descriptions.Item>
            <Descriptions.Item label="耗时">{detail.duration ? `${detail.duration}s` : "-"}</Descriptions.Item>
            <Descriptions.Item label="回滚来源">
              {detail.rollbackFrom ? <Link to={`/releases/${detail.rollbackFrom}`}>#{detail.rollbackFrom}</Link> : "-"}
            </Descriptions.Item>
          </Descriptions>
          {detail.changeDesc && <Alert style={{ marginTop: 12 }} type="info" message={detail.changeDesc} />}
          {detail.errorMsg && <Alert style={{ marginTop: 12 }} type="error" message={detail.errorMsg} />}
          <Space style={{ marginTop: 12 }} wrap>
            {pending && can("thops:release:approve") && (
              <>
                <Button type="primary" icon={<ShieldCheck size={14} />} onClick={() => openApproval(pending, "approve")}>
                  同意（第 {pending.level}/{pending.totalLevel} 级）
                </Button>
                <Button danger icon={<XCircle size={14} />} onClick={() => openApproval(pending, "reject")}>
                  拒绝
                </Button>
              </>
            )}
            {detail.status === 7 && can("thops:gate:exempt") && (
              <Button icon={<ShieldCheck size={14} />} onClick={() => setExemptOpen(true)}>
                申请门禁豁免
              </Button>
            )}
            {(detail.status === 4 || detail.status === 5) && can("thops:release:rollback") && (
              <Button icon={<RotateCcw size={14} />} onClick={() => void rollback()}>
                回滚到上一版本
              </Button>
            )}
            {[1, 2, 3].includes(detail.status) && can("thops:release:cancel") && (
              <Button danger icon={<XCircle size={14} />} onClick={() => void cancel()}>
                取消发布
              </Button>
            )}
            <Button onClick={() => void showTrace()}>追溯链</Button>
          </Space>
        </Card>
      )}

      <div className="run-layout">
        <Card size="small" title="阶段时间线">
          {!detail?.stages?.length ? (
            <Empty description="暂无阶段" />
          ) : (
            <Timeline
              items={detail.stages.map((stage) => ({
                color:
                  stage.status === 2 ? "green" : stage.status === 3 ? "red" : stage.status === 1 ? "blue" : "gray",
                children: (
                  <div>
                    <Space>
                      <strong>{stage.stageName}</strong>
                      <StatusTag map={STAGE_STATUS} value={stage.status} />
                      <span style={{ color: "var(--th-text-muted)", fontSize: 12 }}>
                        {stage.duration ? `${stage.duration}s` : "-"}
                        {stage.exitCode !== undefined && stage.exitCode !== null ? ` / exit ${stage.exitCode}` : ""}
                      </span>
                    </Space>
                    {stage.errorMsg && (
                      <div style={{ color: "#b91c1c", fontSize: 12, marginTop: 4 }}>{stage.errorMsg}</div>
                    )}
                    {stage.logSegment && <pre className="log-view" style={{ maxHeight: 160 }}>{stage.logSegment}</pre>}
                  </div>
                ),
              }))}
            />
          )}
        </Card>
        <Card size="small" title="审批记录">
          <Table<ApprovalVO>
            size="small"
            rowKey="id"
            pagination={false}
            dataSource={detail?.approvals ?? []}
            columns={[
              { title: "级", width: 50, render: (_, row) => `${row.level}/${row.totalLevel}` },
              { title: "类型", width: 90, render: (_, row) => APPROVAL_TYPE[row.type] ?? row.type },
              { title: "状态", width: 90, render: (_, row) => <StatusTag map={APPROVAL_STATUS} value={row.status} /> },
              { title: "渠道", width: 80, render: (_, row) => (row.channel === 1 ? "企微" : row.channel === 2 ? "钉钉" : row.channel === 0 ? "平台" : "-") },
              { title: "审批人", dataIndex: "approverId", width: 100 },
              { title: "处理人", dataIndex: "handleUser", width: 100 },
              { title: "意见", dataIndex: "comment", ellipsis: true },
              { title: "过期时间", dataIndex: "expireAt", width: 160 },
            ]}
          />
        </Card>
      </div>

      <Card size="small" title="部署明细" style={{ marginTop: 16 }}>
        <Table<ReleaseDeployVO>
          size="small"
          rowKey="id"
          pagination={false}
          dataSource={detail?.deploys ?? []}
          locale={{ emptyText: <Empty description="暂无部署明细" /> }}
          expandable={{
            expandedRowRender: (row) =>
              row.logSegment ? <pre className="log-view" style={{ maxHeight: 200 }}>{row.logSegment}</pre> : "无日志",
          }}
          columns={[
            { title: "部署", dataIndex: "deployName", width: 160 },
            {
              title: "主机",
              width: 200,
              render: (_, row) => (row.host ? `${row.host}${row.port ? `:${row.port}` : ""}` : "-"),
            },
            { title: "状态", width: 90, render: (_, row) => <StatusTag map={STAGE_STATUS} value={row.status} /> },
            { title: "退出码", dataIndex: "exitCode", width: 80 },
            { title: "耗时", width: 80, render: (_, row) => (row.duration ? `${row.duration}s` : "-") },
            { title: "错误信息", dataIndex: "errorMsg", ellipsis: true },
          ]}
        />
      </Card>

      <Card size="small" title="发布门禁" style={{ marginTop: 16 }}>
        <Table<GateResultVO>
          size="small"
          rowKey="id"
          pagination={false}
          dataSource={gates}
          locale={{ emptyText: <Empty description="暂无门禁记录" /> }}
          columns={[
            { title: "指标", dataIndex: "metric", render: (value: number) => GATE_METRIC[value] ?? value },
            { title: "实际值", dataIndex: "actual", width: 100 },
            { title: "阈值", width: 120, render: (_, row) => `${row.operator} ${row.threshold ?? "-"}` },
            {
              title: "结果",
              width: 90,
              render: (_, row) => (row.passed === 1 ? <span style={{ color: "#15803d" }}>通过</span> : <span style={{ color: "#b91c1c" }}>未通过</span>),
            },
            { title: "来源", dataIndex: "source", width: 100 },
            {
              title: "报告",
              width: 90,
              render: (_, row) => (row.reportUrl ? <a href={row.reportUrl} target="_blank" rel="noreferrer">查看</a> : "-"),
            },
          ]}
        />
      </Card>

      <Modal
        title={approvalAction === "approve" ? "审批通过" : "审批拒绝"}
        open={approvalOpen}
        onCancel={() => setApprovalOpen(false)}
        onOk={() => void doApproval()}
      >
        <Input.TextArea rows={4} placeholder="审批意见（可选）" value={comment} onChange={(event) => setComment(event.target.value)} />
      </Modal>

      <Modal title="申请门禁豁免" open={exemptOpen} onCancel={() => setExemptOpen(false)} onOk={() => void submitExempt()}>
        <Form form={exemptForm} layout="vertical" requiredMark={false}>
          <Form.Item name="metric" label="豁免指标" initialValue={7}>
            <Select options={Object.entries(GATE_METRIC).map(([value, label]) => ({ value: Number(value), label }))} />
          </Form.Item>
          <Form.Item name="reason" label="申请原因" rules={[{ required: true, message: "请填写原因" }]}>
            <Input.TextArea rows={4} />
          </Form.Item>
        </Form>
      </Modal>
    </>
  );
}
