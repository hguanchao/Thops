import { useEffect, useMemo, useState } from "react";
import { App, Button, Form, Input, Modal, Popconfirm, Select, Space, Table, Tag } from "antd";
import { GitCompare, Lock, Pencil, Plus, RotateCcw, Star, Trash2, Unlock } from "lucide-react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import {
  compareVersions,
  deletePipelines,
  lockVersion,
  pageApps,
  pagePipelines,
  pipelineDetail,
  pipelineVersions,
  rollbackVersion,
  savePipeline,
  setMainPipeline,
} from "@/api/devops";
import { notifyError } from "@/api/request";
import { usePermission } from "@/hooks/usePermission";
import type { AppVO, PipelineVO, PipelineVersionVO, VersionCompareVO } from "@/types/devops";

interface PipelineForm {
  id?: string;
  appId: string;
  code: string;
  name: string;
  description?: string;
  status: number;
}

const DEFAULT_DEFINITION = {
  version: 1,
  variables: [],
  stages: [
    {
      key: "checkout",
      name: "拉取代码",
      type: 1,
      executor: 1,
      dependsOn: [],
      continueOnFail: false,
      tasks: [{ key: "t1", plugin: "git-checkout", with: {}, timeout: 300, continueOnFail: false }],
    },
    {
      key: "build",
      name: "构建",
      type: 2,
      executor: 1,
      dependsOn: ["checkout"],
      continueOnFail: false,
      tasks: [
        {
          key: "t1",
          plugin: "maven-build",
          with: { goal: "clean package -DskipTests" },
          timeout: 1200,
          continueOnFail: false,
        },
      ],
    },
  ],
};

export default function PipelinesPage() {
  const { message } = App.useApp();
  const { can } = usePermission();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const [form] = Form.useForm<PipelineForm>();
  const [rows, setRows] = useState<PipelineVO[]>([]);
  const [total, setTotal] = useState(0);
  const [current, setCurrent] = useState(1);
  const [size, setSize] = useState(10);
  const [loading, setLoading] = useState(false);
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<PipelineVO | null>(null);
  const [apps, setApps] = useState<AppVO[]>([]);
  const [versionOpen, setVersionOpen] = useState(false);
  const [versions, setVersions] = useState<PipelineVersionVO[]>([]);
  const [versionPipeline, setVersionPipeline] = useState<PipelineVO>();
  const [left, setLeft] = useState<number>();
  const [right, setRight] = useState<number>();
  const [compare, setCompare] = useState<VersionCompareVO>();

  const appFilter = params.get("appId") ?? undefined;

  const load = async (page = current, pageSize = size) => {
    setLoading(true);
    try {
      const data = await pagePipelines({
        current: page,
        size: pageSize,
        appId: appFilter,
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
    void load();
    void pageApps({ current: 1, size: 200 }).then((data) => setApps(data.records)).catch(() => setApps([]));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [appFilter]);

  const openCreate = () => {
    setEditing(null);
    form.resetFields();
    form.setFieldsValue({ appId: appFilter ?? apps[0]?.id, status: 1 });
    setOpen(true);
  };

  const openEdit = (row: PipelineVO) => {
    setEditing(row);
    form.setFieldsValue({
      id: row.id,
      appId: row.appId,
      code: row.code,
      name: row.name,
      description: row.description,
      status: row.status,
    });
    setOpen(true);
  };

  const submit = async () => {
    const values = await form.validateFields();
    try {
      if (editing) {
        const detail = await pipelineDetail(editing.id);
        await savePipeline({
          ...values,
          triggers: detail.triggers,
          definition: detail.definition,
        });
        message.success("保存成功，已生成新版本");
        setOpen(false);
        await load();
      } else {
        await savePipeline({ ...values, definition: DEFAULT_DEFINITION, triggers: [] });
        message.success("流水线已创建，请进入画布编排");
        setOpen(false);
        await load();
      }
    } catch (error) {
      notifyError(error);
    }
  };

  const remove = async (id: string) => {
    try {
      await deletePipelines([id]);
      message.success("删除成功");
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const markMain = async (row: PipelineVO) => {
    try {
      await setMainPipeline(row.appId, row.id);
      message.success("已设为主流水线");
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const openVersions = async (row: PipelineVO) => {
    setVersionPipeline(row);
    setCompare(undefined);
    setLeft(undefined);
    setRight(undefined);
    try {
      setVersions(await pipelineVersions(row.id));
      setVersionOpen(true);
    } catch (error) {
      notifyError(error);
    }
  };

  const doCompare = async () => {
    if (!versionPipeline || left === undefined || right === undefined) {
      message.warning("请选择两个版本");
      return;
    }
    try {
      setCompare(await compareVersions(versionPipeline.id, left, right));
    } catch (error) {
      notifyError(error);
    }
  };

  const rollbackTo = async (version: PipelineVersionVO) => {
    if (!versionPipeline) return;
    try {
      const next = await rollbackVersion(versionPipeline.id, version.version);
      message.success(`已回滚为 v${next}（保留版本链）`);
      setVersions(await pipelineVersions(versionPipeline.id));
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const toggleLock = async (version: PipelineVersionVO) => {
    if (!versionPipeline) return;
    try {
      await lockVersion(versionPipeline.id, version.version, version.locked === 1 ? 0 : 1);
      message.success(version.locked === 1 ? "已解锁" : "已锁定");
      setVersions(await pipelineVersions(versionPipeline.id));
    } catch (error) {
      notifyError(error);
    }
  };

  const appOptions = useMemo(
    () => apps.map((item) => ({ value: item.id, label: `${item.name}（${item.code}）` })),
    [apps],
  );

  return (
    <>
      <h2 className="page-title">流水线</h2>
      <p className="page-desc">可视化编排，保存即版本化；锁定版本用于生产发布。</p>

      <Space style={{ marginBottom: 12 }}>
        {can("thops:pipeline:save") && (
          <Button type="primary" icon={<Plus size={14} />} onClick={openCreate}>
            新建流水线
          </Button>
        )}
      </Space>

      <Table<PipelineVO>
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
            title: "流水线",
            render: (_, row) => (
              <Link to={`/pipelines/${row.id}/design`}>
                {row.name}（{row.code}）
              </Link>
            ),
          },
          { title: "应用", width: 180, render: (_, row) => `${row.appName ?? row.appCode}` },
          {
            title: "版本",
            width: 90,
            render: (_, row) => <Tag color="blue">v{row.currentVersion}</Tag>,
          },
          {
            title: "状态",
            width: 90,
            render: (_, row) => (row.status === 1 ? <Tag color="success">启用</Tag> : <Tag>停用</Tag>),
          },
          {
            title: "主流水线",
            width: 100,
            render: (_, row) => (row.main ? <Tag color="gold">主流水线</Tag> : "-"),
          },
          {
            title: "操作",
            width: 220,
            render: (_, row) => (
              <Space>
                <Button size="small" onClick={() => navigate(`/pipelines/${row.id}/design`)}>
                  编排
                </Button>
                <Button size="small" type="text" icon={<GitCompare size={14} />} onClick={() => void openVersions(row)} />
                {can("thops:app:save") && !row.main && (
                  <Button size="small" type="text" icon={<Star size={14} />} onClick={() => void markMain(row)} />
                )}
                {can("thops:pipeline:save") && (
                  <Button size="small" type="text" icon={<Pencil size={14} />} onClick={() => openEdit(row)} />
                )}
                {can("thops:pipeline:deleted") && (
                  <Popconfirm title="删除该流水线？" onConfirm={() => void remove(row.id)}>
                    <Button size="small" type="text" danger icon={<Trash2 size={14} />} />
                  </Popconfirm>
                )}
              </Space>
            ),
          },
        ]}
      />

      <Modal
        title={editing ? "编辑流水线" : "新建流水线"}
        open={open}
        onCancel={() => setOpen(false)}
        onOk={() => void submit()}
        width={560}
      >
        <Form form={form} layout="vertical" requiredMark={false}>
          <Form.Item name="id" hidden>
            <Input />
          </Form.Item>
          <Form.Item name="appId" label="所属应用" rules={[{ required: true, message: "请选择应用" }]}>
            <Select showSearch optionFilterProp="label" options={appOptions} disabled={Boolean(editing)} />
          </Form.Item>
          <Form.Item
            name="code"
            label="流水线编码"
            rules={[
              { required: true, message: "请输入编码" },
              { pattern: /^[a-z][a-z0-9-]{1,63}$/, message: "小写字母开头，仅含小写字母、数字与中划线" },
            ]}
          >
            <Input disabled={Boolean(editing)} placeholder="main" />
          </Form.Item>
          <Form.Item name="name" label="名称" rules={[{ required: true, message: "请输入名称" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="status" label="状态">
            <Select options={[{ value: 1, label: "启用" }, { value: 0, label: "停用" }]} />
          </Form.Item>
          <Form.Item name="description" label="描述">
            <Input.TextArea rows={2} />
          </Form.Item>
        </Form>
      </Modal>

      <Modal title="版本与锁定" open={versionOpen} onCancel={() => setVersionOpen(false)} footer={null} width={720}>
        <Table<PipelineVersionVO>
          size="small"
          rowKey="id"
          pagination={false}
          dataSource={versions}
          columns={[
            { title: "版本", dataIndex: "version", width: 70, render: (value: number) => `v${value}` },
            { title: "备注", dataIndex: "remark" },
            { title: "创建时间", dataIndex: "createTime", width: 180 },
            {
              title: "锁定",
              width: 80,
              render: (_, row) => (row.locked === 1 ? <Tag color="gold">已锁定</Tag> : <Tag>未锁</Tag>),
            },
            {
              title: "操作",
              width: 120,
              render: (_, row) => (
                <Space>
                  <Button
                    size="small"
                    type="text"
                    icon={row.locked === 1 ? <Unlock size={14} /> : <Lock size={14} />}
                    onClick={() => void toggleLock(row)}
                  />
                  <Popconfirm title={`回滚到 v${row.version}？将生成新版本`} onConfirm={() => void rollbackTo(row)}>
                    <Button size="small" type="text" icon={<RotateCcw size={14} />} />
                  </Popconfirm>
                </Space>
              ),
            },
          ]}
        />
        <Space style={{ marginTop: 16 }}>
          <Select
            style={{ width: 110 }}
            placeholder="左侧版本"
            value={left}
            onChange={setLeft}
            options={versions.map((item) => ({ value: item.version, label: `v${item.version}` }))}
          />
          <Select
            style={{ width: 110 }}
            placeholder="右侧版本"
            value={right}
            onChange={setRight}
            options={versions.map((item) => ({ value: item.version, label: `v${item.version}` }))}
          />
          <Button size="small" onClick={() => void doCompare()}>
            对比
          </Button>
        </Space>
        {compare && (
          <pre className="diff-view">
            {compare.diff.map((line, index) => (
              <div
                key={`${index}-${line}`}
                className={line.startsWith("+") ? "diff-add" : line.startsWith("-") ? "diff-del" : undefined}
              >
                {line}
              </div>
            ))}
          </pre>
        )}
      </Modal>
    </>
  );
}
