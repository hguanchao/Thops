import { useEffect, useState } from "react";
import { App, Button, Form, Input, Modal, Popconfirm, Select, Space, Table } from "antd";
import { Archive, Pencil, Plus, Trash2 } from "lucide-react";
import { Link } from "react-router-dom";
import { archiveApp, deleteApps, listProjects, pageApps, pageRepos, saveApp } from "@/api/devops";
import { notifyError } from "@/api/request";
import { pageList as systemPageList } from "@/api/system";
import StatusTag from "@/components/StatusTag";
import { APP_STATUS, BUILD_TYPE } from "@/constants/devops";
import { usePermission } from "@/hooks/usePermission";
import { useAuthStore } from "@/stores/auth";
import type { AppVO, ProjectVO, RepoVO } from "@/types/devops";

interface UserSummary {
  id: string;
  account: string;
  nickname?: string;
}

interface AppForm {
  id?: string;
  projectId: string;
  code: string;
  name: string;
  repoId?: string;
  defaultBranch?: string;
  buildType: number;
  ownerId?: string;
  description?: string;
  status?: number;
}

export default function AppsPage() {
  const { message } = App.useApp();
  const { can } = usePermission();
  const [form] = Form.useForm<AppForm>();
  const [rows, setRows] = useState<AppVO[]>([]);
  const [total, setTotal] = useState(0);
  const [current, setCurrent] = useState(1);
  const [size, setSize] = useState(10);
  const [loading, setLoading] = useState(false);
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<AppVO | null>(null);
  const [projects, setProjects] = useState<ProjectVO[]>([]);
  const [repos, setRepos] = useState<RepoVO[]>([]);
  const [users, setUsers] = useState<UserSummary[]>([]);
  const currentUser = useAuthStore((state) => state.user);

  const load = async (page = current, pageSize = size) => {
    setLoading(true);
    try {
      const data = await pageApps({ current: page, size: pageSize });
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
    void listProjects().then(setProjects).catch(() => setProjects([]));
    void pageRepos({ current: 1, size: 100 }).then((data) => setRepos(data.records)).catch(() => setRepos([]));
    void systemPageList<UserSummary>("user", { current: 1, size: 200 })
      .then((data) => setUsers(data.records))
      .catch(() => setUsers([]));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const openCreate = () => {
    setEditing(null);
    form.resetFields();
    form.setFieldsValue({
      projectId: projects[0]?.id,
      buildType: 1,
      status: 1,
    });
    setOpen(true);
  };

  const openEdit = (row: AppVO) => {
    setEditing(row);
    form.setFieldsValue({
      id: row.id,
      projectId: row.projectId,
      code: row.code,
      name: row.name,
      repoId: row.repoId,
      defaultBranch: row.defaultBranch,
      buildType: row.buildType,
      ownerId: row.ownerId,
      description: row.description,
      status: row.status,
    });
    setOpen(true);
  };

  const submit = async () => {
    const values = await form.validateFields();
    try {
      await saveApp(values);
      message.success("保存成功");
      setOpen(false);
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const userOptions = currentUser && !users.some((item) => item.id === currentUser.userId)
    ? [{ id: currentUser.userId, account: currentUser.account, nickname: currentUser.nickname }, ...users]
    : users;

  const remove = async (id: string) => {
    try {
      await deleteApps([id]);
      message.success("删除成功");
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const archive = async (id: string) => {
    try {
      await archiveApp(id);
      message.success("已归档，历史运行仍可查看");
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  return (
    <>
      <h2 className="page-title">应用</h2>
      <p className="page-desc">应用是平台中心实体：绑定代码源、环境与流水线，编码保存后不可修改。</p>

      <Space style={{ marginBottom: 12 }}>
        {can("thops:app:save") && (
          <Button type="primary" icon={<Plus size={14} />} onClick={openCreate}>
            新建应用
          </Button>
        )}
      </Space>

      <Table<AppVO>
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
            title: "应用",
            render: (_, row) => <Link to={`/apps/${row.id}`}>{row.name}（{row.code}）</Link>,
          },
          { title: "项目", dataIndex: "projectName", width: 140 },
          { title: "代码源", dataIndex: "repoName", width: 160 },
          { title: "分支", dataIndex: "defaultBranch", width: 120 },
          { title: "构建类型", width: 110, render: (_, row) => BUILD_TYPE[row.buildType] ?? row.buildType },
          { title: "状态", width: 90, render: (_, row) => <StatusTag map={APP_STATUS} value={row.status} /> },
          {
            title: "操作",
            width: 170,
            render: (_, row) => (
              <Space>
                {can("thops:app:save") && (
                  <Button size="small" type="text" icon={<Pencil size={14} />} onClick={() => openEdit(row)} />
                )}
                {can("thops:app:archive") && row.status !== 2 && (
                  <Popconfirm title="归档后禁止触发，历史可查，确认？" onConfirm={() => void archive(row.id)}>
                    <Button size="small" type="text" icon={<Archive size={14} />} />
                  </Popconfirm>
                )}
                {can("thops:app:deleted") && (
                  <Popconfirm title="删除该应用？" onConfirm={() => void remove(row.id)}>
                    <Button size="small" type="text" danger icon={<Trash2 size={14} />} />
                  </Popconfirm>
                )}
              </Space>
            ),
          },
        ]}
      />

      <Modal
        title={editing ? "编辑应用" : "新建应用"}
        open={open}
        onCancel={() => setOpen(false)}
        onOk={() => void submit()}
        width={620}
      >
        <Form form={form} layout="vertical" requiredMark={false}>
          <Form.Item name="id" hidden>
            <Input />
          </Form.Item>
          <Form.Item name="projectId" label="归属项目" rules={[{ required: true, message: "请选择项目" }]}>
            <Select
              showSearch
              optionFilterProp="label"
              options={projects.map((item) => ({ value: item.id, label: `${item.name}（${item.code}）` }))}
            />
          </Form.Item>
          <Form.Item
            name="code"
            label="应用编码"
            rules={[
              { required: true, message: "请输入应用编码" },
              { pattern: /^[a-z][a-z0-9-]{2,31}$/, message: "小写字母开头，仅含小写字母、数字与中划线，3~32 位" },
            ]}
            extra="编码生成 Jenkins job 名称，保存后不可修改"
          >
            <Input disabled={Boolean(editing)} placeholder="thops-web" />
          </Form.Item>
          <Form.Item name="name" label="应用名称" rules={[{ required: true, message: "请输入名称" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="repoId" label="代码源">
            <Select
              allowClear
              showSearch
              optionFilterProp="label"
              placeholder="可先建应用，后补绑定"
              options={repos.map((item) => ({ value: item.id, label: item.name }))}
            />
          </Form.Item>
          <Form.Item name="defaultBranch" label="默认分支">
            <Input placeholder="留空取代码源默认分支" />
          </Form.Item>
          <Form.Item name="buildType" label="构建类型" rules={[{ required: true }]}>
            <Select options={Object.entries(BUILD_TYPE).map(([value, label]) => ({ value: Number(value), label }))} />
          </Form.Item>
          <Form.Item name="ownerId" label="负责人">
            <Select
              allowClear
              showSearch
              optionFilterProp="label"
              options={userOptions.map((item) => ({ value: item.id, label: `${item.nickname ?? item.account}（${item.account}）` }))}
            />
          </Form.Item>
          <Form.Item name="status" label="状态">
            <Select options={[{ value: 1, label: "启用" }, { value: 0, label: "停用" }]} />
          </Form.Item>
          <Form.Item name="description" label="描述">
            <Input.TextArea rows={2} />
          </Form.Item>
        </Form>
      </Modal>
    </>
  );
}
