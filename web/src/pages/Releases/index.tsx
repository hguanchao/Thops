import { useEffect, useState } from "react";
import { App, Button, Form, Input, Modal, Select, Space, Table } from "antd";
import { Plus } from "lucide-react";
import { Link, useNavigate } from "react-router-dom";
import { listEnvs, pageApps, pageArtifacts, pageReleases, submitRelease } from "@/api/devops";
import { ApiError, notifyError } from "@/api/request";
import StatusTag from "@/components/StatusTag";
import { ENV_TYPE, RELEASE_STATUS } from "@/constants/devops";
import { usePermission } from "@/hooks/usePermission";
import type { AppVO, ArtifactVO, EnvVO, ReleaseVO } from "@/types/devops";

export default function ReleasesPage() {
  const { message } = App.useApp();
  const { can } = usePermission();
  const navigate = useNavigate();
  const [form] = Form.useForm();
  const [rows, setRows] = useState<ReleaseVO[]>([]);
  const [total, setTotal] = useState(0);
  const [current, setCurrent] = useState(1);
  const [size, setSize] = useState(10);
  const [loading, setLoading] = useState(false);
  const [apps, setApps] = useState<AppVO[]>([]);
  const [filterEnvs, setFilterEnvs] = useState<EnvVO[]>([]);
  const [formEnvs, setFormEnvs] = useState<EnvVO[]>([]);
  const [artifacts, setArtifacts] = useState<ArtifactVO[]>([]);
  const [appId, setAppId] = useState<string>();
  const [envId, setEnvId] = useState<string>();
  const [status, setStatus] = useState<number>();
  const [open, setOpen] = useState(false);
  const selectedEnvId = Form.useWatch("envId", form);
  const selectedEnv = formEnvs.find((item) => item.id === selectedEnvId);
  const availableArtifacts = selectedEnv?.type === 3 ? artifacts.filter((item) => item.promoted === 1) : artifacts;

  const load = async (page = current, pageSize = size) => {
    setLoading(true);
    try {
      const data = await pageReleases({ current: page, size: pageSize, appId, envId, status });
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
  }, [appId, envId, status]);

  useEffect(() => {
    void pageApps({ current: 1, size: 200 }).then((data) => setApps(data.records)).catch(() => setApps([]));
  }, []);

  useEffect(() => {
    if (!appId) {
      setFilterEnvs([]);
      setEnvId(undefined);
      return;
    }
    void listEnvs(appId).then(setFilterEnvs).catch(() => setFilterEnvs([]));
  }, [appId]);

  const openSubmit = () => {
    form.resetFields();
    form.setFieldsValue({ strategy: 1 });
    setArtifacts([]);
    setFormEnvs([]);
    setOpen(true);
  };

  const loadArtifacts = async (value: string) => {
    try {
      const data = await pageArtifacts({ current: 1, size: 100, appId: value });
      setArtifacts(data.records);
    } catch (error) {
      notifyError(error);
    }
  };

  const submit = async () => {
    const values = await form.validateFields();
    try {
      const id = await submitRelease(values);
      message.success("发布单已提交");
      setOpen(false);
      navigate(`/releases/${id}`);
    } catch (error) {
      if (error instanceof ApiError && error.code === 40006 && error.data) {
        message.warning(error.message);
        setOpen(false);
        navigate(`/releases/${String(error.data)}`);
      } else {
        notifyError(error);
      }
    }
  };

  return (
    <>
      <h2 className="page-title">发布</h2>
      <p className="page-desc">从制品创建发布单：审批、部署、门禁与回滚全过程可追溯。</p>

      <Space style={{ marginBottom: 12 }} wrap>
        {can("thops:release:submit") && (
          <Button type="primary" icon={<Plus size={14} />} onClick={openSubmit}>
            创建发布单
          </Button>
        )}
        <Select
          style={{ width: 220 }}
          allowClear
          showSearch
          optionFilterProp="label"
          placeholder="应用"
          value={appId}
          onChange={setAppId}
          options={apps.map((item) => ({ value: item.id, label: `${item.name}（${item.code}）` }))}
        />
        <Select
          style={{ width: 180 }}
          allowClear
          placeholder={appId ? "环境" : "先选应用"}
          disabled={!appId}
          value={envId}
          onChange={setEnvId}
          options={filterEnvs.map((item) => ({ value: item.id, label: `${item.name}（${ENV_TYPE[item.type]}）` }))}
        />
        <Select
          style={{ width: 160 }}
          allowClear
          placeholder="状态"
          value={status}
          onChange={setStatus}
          options={Object.entries(RELEASE_STATUS).map(([value, meta]) => ({ value: Number(value), label: meta.text }))}
        />
      </Space>

      <Table<ReleaseVO>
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
            title: "发布单",
            render: (_, row) => (
              <Link to={`/releases/${row.id}`}>
                #{row.id} · {row.appName ?? row.appCode} / {row.envName ?? row.envCode}
              </Link>
            ),
          },
          { title: "制品", dataIndex: "artifactTag", width: 180 },
          { title: "类型", width: 80, render: (_, row) => (row.type === 2 ? "回滚" : "发布") },
          { title: "状态", width: 110, render: (_, row) => <StatusTag map={RELEASE_STATUS} value={row.status} /> },
          { title: "变更说明", dataIndex: "changeDesc", ellipsis: true },
          { title: "耗时", width: 90, render: (_, row) => (row.duration ? `${row.duration}s` : "-") },
          { title: "创建时间", dataIndex: "createTime", width: 165 },
        ]}
      />

      <Modal title="创建发布单" open={open} onCancel={() => setOpen(false)} onOk={() => void submit()} width={600}>
        <Form form={form} layout="vertical" requiredMark={false}>
          <Form.Item name="appId" label="应用" rules={[{ required: true, message: "请选择应用" }]}>
            <Select
              showSearch
              optionFilterProp="label"
              options={apps.map((item) => ({ value: item.id, label: `${item.name}（${item.code}）` }))}
              onChange={(value) => {
                form.setFieldsValue({ artifactId: undefined, envId: undefined });
                void loadArtifacts(value);
                void listEnvs(value).then(setFormEnvs).catch(() => setFormEnvs([]));
              }}
            />
          </Form.Item>
          <Form.Item name="artifactId" label="制品" rules={[{ required: true, message: "请选择制品" }]}>
            <Select
              showSearch
              optionFilterProp="label"
              options={availableArtifacts.map((item) => ({
                value: item.id,
                label: `${item.tag}${item.promoted === 1 ? "（可发生产）" : ""}`,
              }))}
            />
          </Form.Item>
          <Form.Item name="envId" label="环境" rules={[{ required: true, message: "请选择环境" }]}>
            <Select
              placeholder="先选择应用"
              disabled={formEnvs.length === 0}
              options={formEnvs.map((item) => ({ value: item.id, label: `${item.name}（${ENV_TYPE[item.type]}）` }))}
              onChange={(value) => {
                const env = formEnvs.find((item) => item.id === value);
                const artifactId = form.getFieldValue("artifactId");
                if (env?.type === 3 && artifacts.find((item) => item.id === artifactId)?.promoted !== 1) {
                  form.setFieldsValue({ artifactId: undefined });
                }
              }}
            />
          </Form.Item>
          <Form.Item name="strategy" label="发布策略">
            <Select options={[
              { value: 1, label: "滚动" },
              { value: 2, label: "重启" },
              { value: 3, label: "蓝绿（保留旧实例可回滚）" },
              { value: 4, label: "灰度（按批次放量）" },
            ]} />
          </Form.Item>
          <Form.Item name="changeDesc" label="变更说明">
            <Input.TextArea rows={3} />
          </Form.Item>
        </Form>
      </Modal>
    </>
  );
}
