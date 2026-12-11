import { useEffect, useState } from "react";
import { App, Button, Input, Popconfirm, Select, Space, Table } from "antd";
import { XCircle } from "lucide-react";
import { Link } from "react-router-dom";
import { cancelRun, pageApps, pageRuns } from "@/api/devops";
import { notifyError } from "@/api/request";
import StatusTag from "@/components/StatusTag";
import { RUN_STATUS, TRIGGER_TYPE } from "@/constants/devops";
import { usePermission } from "@/hooks/usePermission";
import type { AppVO, RunVO } from "@/types/devops";
import { formatDuration } from "@/utils/format";

export default function RunsPage() {
  const { message } = App.useApp();
  const { can } = usePermission();
  const [rows, setRows] = useState<RunVO[]>([]);
  const [total, setTotal] = useState(0);
  const [current, setCurrent] = useState(1);
  const [size, setSize] = useState(10);
  const [loading, setLoading] = useState(false);
  const [apps, setApps] = useState<AppVO[]>([]);
  const [appId, setAppId] = useState<string>();
  const [status, setStatus] = useState<number>();
  const [branch, setBranch] = useState("");

  const load = async (page = current, pageSize = size) => {
    setLoading(true);
    try {
      const data = await pageRuns({ current: page, size: pageSize, appId, status, branch: branch || undefined });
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
    setCurrent(1);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [appId, status]);

  useEffect(() => {
    void pageApps({ current: 1, size: 200 }).then((data) => setApps(data.records)).catch(() => setApps([]));
  }, []);

  const cancel = async (id: string) => {
    try {
      await cancelRun(id);
      message.success("已取消");
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  return (
    <>
      <h2 className="page-title">运行</h2>
      <p className="page-desc">构建运行状态、阶段耗时、日志与 AI 归因入口。</p>

      <Space style={{ marginBottom: 12 }} wrap>
        <Select
          style={{ width: 220 }}
          allowClear
          showSearch
          optionFilterProp="label"
          placeholder="按应用筛选"
          value={appId}
          onChange={setAppId}
          options={apps.map((item) => ({ value: item.id, label: `${item.name}（${item.code}）` }))}
        />
        <Select
          style={{ width: 150 }}
          allowClear
          placeholder="状态"
          value={status}
          onChange={setStatus}
          options={Object.entries(RUN_STATUS).map(([value, meta]) => ({ value: Number(value), label: meta.text }))}
        />
        <Input
          style={{ width: 180 }}
          placeholder="分支"
          value={branch}
          onChange={(event) => setBranch(event.target.value)}
          onPressEnter={() => void load(1)}
        />
        <Button onClick={() => void load(1)}>查询</Button>
      </Space>

      <Table<RunVO>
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
          {
            title: "运行",
            render: (_, row) => (
              <Link to={`/runs/${row.id}`}>
                #{row.id} · {row.appName ?? row.appCode} / {row.pipelineName ?? row.pipelineCode}
              </Link>
            ),
          },
          { title: "分支", dataIndex: "branch", width: 130 },
          { title: "commit", dataIndex: "commitSha", width: 100, render: (value: string) => value?.slice(0, 8) ?? "-" },
          { title: "触发", width: 80, render: (_, row) => TRIGGER_TYPE[row.triggerType] ?? row.triggerType },
          { title: "触发人", dataIndex: "triggerAccount", width: 110 },
          { title: "状态", width: 100, render: (_, row) => <StatusTag map={RUN_STATUS} value={row.status} /> },
          { title: "耗时", width: 90, render: (_, row) => formatDuration(row.duration) },
          { title: "开始时间", dataIndex: "startedAt", width: 165 },
          {
            title: "操作",
            width: 90,
            render: (_, row) =>
              can("thops:run:cancel") && (row.status === 0 || row.status === 1) ? (
                <Popconfirm title="取消该运行？" onConfirm={() => void cancel(row.id)}>
                  <Button size="small" danger type="text" icon={<XCircle size={14} />} />
                </Popconfirm>
              ) : null,
          },
        ]}
      />
    </>
  );
}
