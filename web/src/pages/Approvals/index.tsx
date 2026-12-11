import { useEffect, useState } from "react";
import { App, Button, Input, Modal, Select, Space, Table } from "antd";
import { Check, X } from "lucide-react";
import { Link, useSearchParams } from "react-router-dom";
import { handleApproval, pageApprovals } from "@/api/devops";
import { notifyError } from "@/api/request";
import StatusTag from "@/components/StatusTag";
import { APPROVAL_STATUS, APPROVAL_TYPE } from "@/constants/devops";
import { usePermission } from "@/hooks/usePermission";
import type { ApprovalVO } from "@/types/devops";

export default function ApprovalsPage() {
  const { message } = App.useApp();
  const { can } = usePermission();
  const [params] = useSearchParams();
  const [rows, setRows] = useState<ApprovalVO[]>([]);
  const [total, setTotal] = useState(0);
  const [current, setCurrent] = useState(1);
  const [size, setSize] = useState(10);
  const [loading, setLoading] = useState(false);
  const [status, setStatus] = useState<number | undefined>(0);
  const [type, setType] = useState<number>();
  const [selected, setSelected] = useState<ApprovalVO>();
  const [action, setAction] = useState<"approve" | "reject">("approve");
  const [comment, setComment] = useState("");
  const [open, setOpen] = useState(false);

  const releaseId = params.get("releaseId") ?? undefined;
  const runId = params.get("runId") ?? undefined;

  const load = async (page = current, pageSize = size) => {
    setLoading(true);
    try {
      const data = await pageApprovals({ current: page, size: pageSize, status, type, releaseId, runId });
      setRows(data.records);
      setTotal(data.total);
    } catch (error) {
      notifyError(error);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load(1);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [status, type, releaseId, runId]);

  const openHandle = (row: ApprovalVO, next: "approve" | "reject") => {
    setSelected(row);
    setAction(next);
    setComment("");
    setOpen(true);
  };

  const submit = async () => {
    if (!selected) return;
    try {
      await handleApproval({ id: selected.id, action, comment });
      message.success(action === "approve" ? "已通过" : "已拒绝");
      setOpen(false);
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  return (
    <>
      <h2 className="page-title">审批</h2>
      <p className="page-desc">发布审批与流水线审批的统一入口；IM 双通道处理结果同样落在这里。</p>

      <Space style={{ marginBottom: 12 }} wrap>
        <Select
          style={{ width: 150 }}
          allowClear
          placeholder="状态"
          value={status}
          onChange={(value) => {
            setStatus(value);
            setCurrent(1);
          }}
          options={Object.entries(APPROVAL_STATUS).map(([value, meta]) => ({ value: Number(value), label: meta.text }))}
        />
        <Select
          style={{ width: 150 }}
          allowClear
          placeholder="类型"
          value={type}
          onChange={(value) => {
            setType(value);
            setCurrent(1);
          }}
          options={Object.entries(APPROVAL_TYPE).map(([value, label]) => ({ value: Number(value), label }))}
        />
        <Button onClick={() => void load(1)}>查询</Button>
      </Space>

      <Table<ApprovalVO>
        rowKey="id"
        loading={loading}
        dataSource={rows}
        pagination={{
          current,
          pageSize: size,
          total,
          showSizeChanger: true,
          onChange: (page, pageSize) => {
            setCurrent(page);
            setSize(pageSize);
            void load(page, pageSize);
          },
        }}
        columns={[
          { title: "审批单", dataIndex: "id", width: 190 },
          { title: "类型", width: 110, render: (_, row) => APPROVAL_TYPE[row.type] ?? row.type },
          {
            title: "关联对象",
            width: 160,
            render: (_, row) =>
              row.releaseId ? (
                <Link to={`/releases/${row.releaseId}`}>发布 #{row.releaseId}</Link>
              ) : row.runId ? (
                <Link to={`/runs/${row.runId}`}>运行 #{row.runId}</Link>
              ) : (
                "-"
              ),
          },
          { title: "级别", width: 70, render: (_, row) => `${row.level}/${row.totalLevel}` },
          { title: "状态", width: 100, render: (_, row) => <StatusTag map={APPROVAL_STATUS} value={row.status} /> },
          { title: "审批人", dataIndex: "approverId", width: 120 },
          { title: "意见", dataIndex: "comment", ellipsis: true },
          { title: "过期时间", dataIndex: "expireAt", width: 165 },
          {
            title: "操作",
            width: 120,
            render: (_, row) =>
              row.status === 0 &&
              can("thops:release:approve") && (
                <Space>
                  <Button size="small" type="text" icon={<Check size={14} />} onClick={() => openHandle(row, "approve")} />
                  <Button size="small" type="text" danger icon={<X size={14} />} onClick={() => openHandle(row, "reject")} />
                </Space>
              ),
          },
        ]}
      />

      <Modal
        title={action === "approve" ? "审批通过" : "审批拒绝"}
        open={open}
        onCancel={() => setOpen(false)}
        onOk={() => void submit()}
      >
        <Input.TextArea rows={4} placeholder="审批意见（可选）" value={comment} onChange={(event) => setComment(event.target.value)} />
      </Modal>
    </>
  );
}
