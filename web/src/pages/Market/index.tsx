import { useEffect, useState } from "react";
import { App, Button, Form, Input, Modal, Rate, Select, Space, Table, Tag, Tabs } from "antd";
import { Plus, Search } from "lucide-react";
import {
  addPluginVersion,
  grantPlugin,
  listProjects,
  offlinePlugin,
  pagePlugins,
  pluginDetail,
  pluginGrants,
  ratePlugin,
  revokePlugin,
  savePlugin,
} from "@/api/devops";
import { notifyError } from "@/api/request";
import { usePermission } from "@/hooks/usePermission";
import type { ID, PluginDetailVO, PluginGrantVO, PluginMarketVO, ProjectVO } from "@/types/devops";

const CATEGORIES = ["SHELL", "BUILD", "TEST", "SCAN", "DEPLOY", "OTHER"];

export default function MarketPage() {
  const { message } = App.useApp();
  const { can } = usePermission();
  const [rows, setRows] = useState<PluginMarketVO[]>([]);
  const [total, setTotal] = useState(0);
  const [current, setCurrent] = useState(1);
  const [keyword, setKeyword] = useState("");
  const [category, setCategory] = useState<string>();
  const [scope, setScope] = useState<string>();
  const [loading, setLoading] = useState(false);
  const [projects, setProjects] = useState<ProjectVO[]>([]);
  const [detail, setDetail] = useState<PluginDetailVO>();
  const [grants, setGrants] = useState<PluginGrantVO[]>([]);
  const [detailOpen, setDetailOpen] = useState(false);
  const [editOpen, setEditOpen] = useState(false);
  const [editing, setEditing] = useState<PluginMarketVO>();
  const [versionOpen, setVersionOpen] = useState(false);
  const [grantOpen, setGrantOpen] = useState(false);
  const [form] = Form.useForm();
  const [versionForm] = Form.useForm();
  const [grantForm] = Form.useForm();

  const load = async () => {
    setLoading(true);
    try {
      const data = await pagePlugins({ current, size: 20, keyword, category, scope });
      setRows(data.records);
      setTotal(data.total);
    } catch (error) {
      notifyError(error);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [current]);

  useEffect(() => {
    void listProjects().then(setProjects).catch(() => setProjects([]));
  }, []);

  const openDetail = async (row: PluginMarketVO) => {
    setDetail(row as PluginDetailVO);
    setDetailOpen(true);
    await refreshDetail(row.id);
  };

  const refreshDetail = async (id: ID) => {
    try {
      setDetail(await pluginDetail(id));
      setGrants(await pluginGrants(id));
    } catch (error) {
      notifyError(error);
    }
  };

  const openEdit = (row?: PluginMarketVO) => {
    setEditing(row);
    form.resetFields();
    form.setFieldsValue(
      row ?? { scope: "THIRD_PARTY", category: "OTHER", stageTypes: "1,2,3,4,5,6", status: 1 },
    );
    setEditOpen(true);
  };

  const submitEdit = async () => {
    const values = await form.validateFields();
    try {
      await savePlugin({ ...values, id: editing?.id });
      message.success("保存成功");
      setEditOpen(false);
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const submitVersion = async () => {
    const values = await versionForm.validateFields();
    try {
      await addPluginVersion({ ...values, pluginId: detail?.id });
      message.success("版本已注册");
      setVersionOpen(false);
      versionForm.resetFields();
      await refreshDetail(detail!.id);
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const submitGrant = async () => {
    const values = await grantForm.validateFields();
    try {
      await grantPlugin({ pluginId: detail?.id, projectId: values.projectId });
      message.success("授权成功");
      setGrantOpen(false);
      grantForm.resetFields();
      await refreshDetail(detail!.id);
    } catch (error) {
      notifyError(error);
    }
  };

  const doRate = async (rating: number) => {
    if (!detail) return;
    try {
      await ratePlugin(detail.id, rating);
      await refreshDetail(detail.id);
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const columns = [
    { title: "插件", dataIndex: "name", render: (_: unknown, row: PluginMarketVO) => (
      <div>
        <div>{row.name} {row.official === 1 && <Tag color="blue">官方</Tag>}</div>
        <div style={{ color: "#999", fontSize: 12 }}>{row.code}</div>
      </div>
    ) },
    { title: "分类", dataIndex: "category" },
    { title: "范围", dataIndex: "scope", render: (value: string) => value === "OFFICIAL" ? "官方" : "三方" },
    { title: "最新版本", dataIndex: "latestVersion" },
    { title: "评分", dataIndex: "rating", render: (value: number) => <Rate disabled allowHalf value={value} style={{ fontSize: 12 }} /> },
    { title: "使用量", dataIndex: "usageCount", sorter: (a: PluginMarketVO, b: PluginMarketVO) => a.usageCount - b.usageCount },
    { title: "状态", dataIndex: "status", render: (value: number) => value === 1 ? <Tag color="green">上架</Tag> : <Tag>下架</Tag> },
    { title: "操作", render: (_: unknown, row: PluginMarketVO) => (
      <Space size="small">
        <Button type="link" size="small" onClick={() => void openDetail(row)}>详情</Button>
        {can("thops:plugin:save") && row.status === 1 && (
          <Button type="link" size="small" danger onClick={() => void offlinePlugin(row.id).then(load).catch(notifyError)}>下架</Button>
        )}
      </Space>
    ) },
  ];

  return (
    <div>
      <div style={{ display: "flex", gap: 8, marginBottom: 16, flexWrap: "wrap" }}>
        <Input prefix={<Search size={14} />} placeholder="名称或编码" allowClear value={keyword}
          onChange={(event) => setKeyword(event.target.value)} style={{ width: 200 }} />
        <Select placeholder="分类" allowClear options={CATEGORIES.map((value) => ({ value, label: value }))}
          value={category} onChange={setCategory} style={{ width: 130 }} />
        <Select placeholder="范围" allowClear options={[{ value: "OFFICIAL", label: "官方" }, { value: "THIRD_PARTY", label: "三方" }]}
          value={scope} onChange={setScope} style={{ width: 120 }} />
        <Button type="primary" onClick={() => { setCurrent(1); void load(); }}>查询</Button>
        {can("thops:plugin:save") && <Button icon={<Plus size={14} />} onClick={() => openEdit()}>注册插件</Button>}
      </div>

      <Table rowKey="id" columns={columns} dataSource={rows} loading={loading} size="middle"
        pagination={{ current, total, pageSize: 20, onChange: setCurrent }} />

      <Modal title="插件详情" open={detailOpen} onCancel={() => setDetailOpen(false)} footer={null} width={820}>
        {detail && (
          <Tabs items={[
            {
              key: "base", label: "基本信息", children: (
                <div>
                  <p><b>{detail.name}</b>（{detail.code}） {detail.category} · {detail.scope}</p>
                  <p>{detail.description}</p>
                  <p>评分：<Rate allowHalf value={Number(detail.rating)} onChange={(value) => void doRate(value)} /></p>
                  <p>使用量：{detail.usageCount} · 已授权项目：{detail.projectIds?.length ?? 0}</p>
                  <Space>
                    {can("thops:plugin:save") && (
                      <Button onClick={() => { versionForm.resetFields(); setVersionOpen(true); }}>注册版本</Button>
                    )}
                    {can("thops:plugin:grant") && (
                      <Button onClick={() => { grantForm.resetFields(); setGrantOpen(true); }}>授权项目</Button>
                    )}
                  </Space>
                  <Table rowKey="id" size="small" style={{ marginTop: 16 }}
                    dataSource={detail.versions ?? []}
                    columns={[
                      { title: "版本", dataIndex: "version" },
                      { title: "镜像", dataIndex: "image" },
                      { title: "说明", dataIndex: "remark" },
                      { title: "创建时间", dataIndex: "createTime" },
                    ]} />
                </div>
              ),
            },
            {
              key: "grant", label: "授权管理", children: (
                <Table rowKey="id" size="small" dataSource={grants}
                  columns={[
                    { title: "项目", dataIndex: "projectName" },
                    { title: "项目ID", dataIndex: "projectId" },
                    { title: "操作", render: (_: unknown, row: PluginGrantVO) => (
                      <Button type="link" size="small" danger
                        onClick={() => void revokePlugin(row.id).then(() => refreshDetail(detail.id)).catch(notifyError)}>取消</Button>
                    ) },
                  ]} />
              ),
            },
          ]} />
        )}
      </Modal>

      <Modal title={editing ? "编辑插件" : "注册插件"} open={editOpen} onOk={() => void submitEdit()}
        onCancel={() => setEditOpen(false)} width={560}>
        <Form form={form} layout="vertical">
          <Form.Item name="code" label="编码" rules={[{ required: true }]}>
            <Input disabled={Boolean(editing)} />
          </Form.Item>
          <Form.Item name="name" label="名称" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="scope" label="范围" rules={[{ required: true }]}>
            <Select options={[{ value: "OFFICIAL", label: "官方" }, { value: "THIRD_PARTY", label: "三方" }]} />
          </Form.Item>
          <Form.Item name="category" label="分类"><Select options={CATEGORIES.map((value) => ({ value, label: value }))} /></Form.Item>
          <Form.Item name="stageTypes" label="适用阶段" extra="逗号分隔的阶段编码，默认 1-6"><Input /></Form.Item>
          <Form.Item name="description" label="描述"><Input.TextArea rows={2} /></Form.Item>
        </Form>
      </Modal>

      <Modal title="注册版本" open={versionOpen} onOk={() => void submitVersion()} onCancel={() => setVersionOpen(false)}>
        <Form form={versionForm} layout="vertical">
          <Form.Item name="version" label="版本号" rules={[{ required: true }]}><Input placeholder="1.0.0" /></Form.Item>
          <Form.Item name="paramSchema" label="参数 JSON Schema"><Input.TextArea rows={3} placeholder='{"type":"object","properties":{}}' /></Form.Item>
          <Form.Item name="image" label="镜像地址"><Input /></Form.Item>
          <Form.Item name="remark" label="版本说明"><Input /></Form.Item>
        </Form>
      </Modal>

      <Modal title="授权项目" open={grantOpen} onOk={() => void submitGrant()} onCancel={() => setGrantOpen(false)}>
        <Form form={grantForm} layout="vertical">
          <Form.Item name="projectId" label="项目" rules={[{ required: true }]}>
            <Select options={projects.map((project) => ({ value: project.id, label: project.name }))} />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
