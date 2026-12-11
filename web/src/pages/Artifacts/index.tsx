import { useEffect, useState } from "react";
import { App, Button, Descriptions, Drawer, Input, Popconfirm, Select, Space, Table, Tag, Typography } from "antd";
import { ArrowUpCircle, Copy, Trash2 } from "lucide-react";
import { Link, useSearchParams } from "react-router-dom";
import { artifactDetail, deleteArtifacts, pageApps, pageArtifacts, promoteArtifact } from "@/api/devops";
import { notifyError } from "@/api/request";
import StatusTag from "@/components/StatusTag";
import { RELEASE_STATUS } from "@/constants/devops";
import { usePermission } from "@/hooks/usePermission";
import type { AppVO, ArtifactDetailVO, ArtifactVO } from "@/types/devops";

export default function ArtifactsPage() {
  const { message } = App.useApp();
  const { can } = usePermission();
  const [params] = useSearchParams();
  const [rows, setRows] = useState<ArtifactVO[]>([]);
  const [total, setTotal] = useState(0);
  const [current, setCurrent] = useState(1);
  const [size, setSize] = useState(10);
  const [loading, setLoading] = useState(false);
  const [apps, setApps] = useState<AppVO[]>([]);
  const [appId, setAppId] = useState<string | undefined>(params.get("appId") ?? undefined);
  const [promoted, setPromoted] = useState<number>();
  const [branch, setBranch] = useState("");
  const [startTime, setStartTime] = useState("");
  const [endTime, setEndTime] = useState("");
  const [detail, setDetail] = useState<ArtifactDetailVO>();
  const [drawerOpen, setDrawerOpen] = useState(false);

  const load = async (page = current, pageSize = size) => {
    setLoading(true);
    try {
      const data = await pageArtifacts({
        current: page,
        size: pageSize,
        appId,
        promoted,
        branch: branch || undefined,
        startTime: startTime || undefined,
        endTime: endTime || undefined,
      });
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
  }, [appId, promoted]);

  useEffect(() => {
    void pageApps({ current: 1, size: 200 }).then((data) => setApps(data.records)).catch(() => setApps([]));
  }, []);

  const openDetail = async (id: string) => {
    try {
      setDetail(await artifactDetail(id));
      setDrawerOpen(true);
    } catch (error) {
      notifyError(error);
    }
  };

  const promote = async (id: string) => {
    try {
      await promoteArtifact(id);
      message.success("已标记为可发生产");
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const remove = async (id: string) => {
    try {
      await deleteArtifacts([id]);
      message.success("删除成功");
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const pullCommand = detail ? `docker pull ${detail.registry ? `${detail.registry}/` : ""}${detail.image}:${detail.tag}` : "";

  const copyPull = async () => {
    try {
      await navigator.clipboard.writeText(pullCommand);
      message.success("已复制");
    } catch {
      message.error("复制失败，请手动选择文本");
    }
  };

  return (
    <>
      <h2 className="page-title">制品</h2>
      <p className="page-desc">构建产物以 Harbor 镜像登记；制品是发布的唯一入口。</p>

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
        <Input
          style={{ width: 160 }}
          allowClear
          placeholder="分支"
          value={branch}
          onChange={(event) => setBranch(event.target.value)}
        />
        <Input
          style={{ width: 150 }}
          type="date"
          value={startTime}
          onChange={(event) => setStartTime(event.target.value)}
        />
        <Input
          style={{ width: 150 }}
          type="date"
          value={endTime}
          onChange={(event) => setEndTime(event.target.value)}
        />
        <Select
          style={{ width: 150 }}
          allowClear
          placeholder="晋级状态"
          value={promoted}
          onChange={setPromoted}
          options={[{ value: 1, label: "已晋级" }, { value: 0, label: "未晋级" }]}
        />
        <Button onClick={() => void load(1)}>查询</Button>
      </Space>

      <Table<ArtifactVO>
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
            title: "制品",
            render: (_, row) => <a onClick={() => void openDetail(row.id)}>{row.image}:{row.tag}</a>,
          },
          { title: "应用", width: 180, render: (_, row) => row.appName ?? row.appCode },
          { title: "分支", dataIndex: "branch", width: 120 },
          { title: "commit", dataIndex: "commitSha", width: 100, render: (value: string) => value?.slice(0, 8) ?? "-" },
          { title: "digest", dataIndex: "digest", width: 150, render: (value: string) => value?.slice(0, 19) },
          { title: "晋级", width: 90, render: (_, row) => (row.promoted === 1 ? <Tag color="gold">可发生产</Tag> : <Tag>未晋级</Tag>) },
          { title: "创建时间", dataIndex: "createTime", width: 165 },
          {
            title: "操作",
            width: 120,
            render: (_, row) => (
              <Space>
                {can("thops:artifact:promote") && row.promoted !== 1 && (
                  <Popconfirm title="确认该制品已通过 staging 验证？" onConfirm={() => void promote(row.id)}>
                    <Button size="small" type="text" icon={<ArrowUpCircle size={14} />} />
                  </Popconfirm>
                )}
                {can("thops:artifact:deleted") && (
                  <Popconfirm title="删除该制品元数据？" onConfirm={() => void remove(row.id)}>
                    <Button size="small" type="text" danger icon={<Trash2 size={14} />} />
                  </Popconfirm>
                )}
              </Space>
            ),
          },
        ]}
      />

      <Drawer title="制品详情" width={620} open={drawerOpen} onClose={() => setDrawerOpen(false)}>
        {detail && (
          <Space direction="vertical" style={{ width: "100%" }} size={16}>
            <Descriptions column={1} size="small">
              <Descriptions.Item label="镜像">{detail.image}</Descriptions.Item>
              <Descriptions.Item label="tag">{detail.tag}</Descriptions.Item>
              <Descriptions.Item label="digest">{detail.digest}</Descriptions.Item>
              <Descriptions.Item label="应用">{detail.appName ?? detail.appCode}</Descriptions.Item>
              <Descriptions.Item label="分支 / commit">{detail.branch} / {detail.commitSha}</Descriptions.Item>
              <Descriptions.Item label="来源运行">
                {detail.runId ? <Link to={`/runs/${detail.runId}`}>#{detail.runId}</Link> : "-"}
              </Descriptions.Item>
            </Descriptions>
            <div>
              <Typography.Text type="secondary">拉取命令</Typography.Text>
              <Space.Compact style={{ width: "100%", marginTop: 6 }}>
                <Input value={pullCommand} readOnly />
                <Button icon={<Copy size={14} />} onClick={() => void copyPull()} />
              </Space.Compact>
            </div>
            <div>
              <Typography.Text type="secondary">使用过该制品的发布</Typography.Text>
              <Table
                size="small"
                rowKey="id"
                pagination={false}
                dataSource={detail.releases}
                columns={[
                  {
                    title: "发布单",
                    render: (_, row) => <Link to={`/releases/${row.id}`}>#{row.id}</Link>,
                  },
                  { title: "环境", dataIndex: "envName" },
                  { title: "状态", width: 100, render: (_, row) => <StatusTag map={RELEASE_STATUS} value={row.status} /> },
                ]}
              />
            </div>
          </Space>
        )}
      </Drawer>
    </>
  );
}
