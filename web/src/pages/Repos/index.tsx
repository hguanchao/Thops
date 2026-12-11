import { useEffect, useState } from "react";
import { App, Button, Form, Input, Modal, Popconfirm, Select, Space, Table, Tag } from "antd";
import { FlaskConical, Pencil, Plus, Trash2 } from "lucide-react";
import { deleteRepos, pageRepos, saveRepo, testRepo } from "@/api/devops";
import { notifyError } from "@/api/request";
import { usePermission } from "@/hooks/usePermission";
import type { RepoVO } from "@/types/devops";

const REPO_TYPES = [
  { value: 1, label: "GitHub" },
  { value: 2, label: "Gitee" },
  { value: 3, label: "GitLab" },
];

interface RepoForm {
  id?: string;
  name: string;
  type: number;
  url: string;
  token?: string;
  defaultBranch?: string;
  remark?: string;
}

export default function ReposPage() {
  const { message } = App.useApp();
  const { can } = usePermission();
  const [form] = Form.useForm<RepoForm>();
  const [rows, setRows] = useState<RepoVO[]>([]);
  const [total, setTotal] = useState(0);
  const [current, setCurrent] = useState(1);
  const [size, setSize] = useState(10);
  const [loading, setLoading] = useState(false);
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<RepoVO | null>(null);
  const [testing, setTesting] = useState(false);

  const load = async (page = current, pageSize = size) => {
    setLoading(true);
    try {
      const data = await pageRepos({ current: page, size: pageSize });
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
  }, []);

  const openCreate = () => {
    setEditing(null);
    form.resetFields();
    form.setFieldsValue({ type: 1 });
    setOpen(true);
  };

  const openEdit = (row: RepoVO) => {
    setEditing(row);
    form.setFieldsValue({
      id: row.id,
      name: row.name,
      type: row.type,
      url: row.url,
      defaultBranch: row.defaultBranch,
      remark: row.remark,
    });
    setOpen(true);
  };

  const submit = async () => {
    const values = await form.validateFields();
    try {
      await saveRepo(values);
      message.success("保存成功");
      setOpen(false);
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const testConnection = async () => {
    const values = await form.validateFields();
    setTesting(true);
    try {
      const result = await testRepo(values);
      message.success(`连接成功，默认分支 ${result.defaultBranch ?? "-"}，耗时 ${result.latencyMs ?? 0}ms`);
    } catch (error) {
      notifyError(error);
    } finally {
      setTesting(false);
    }
  };

  const remove = async (id: string) => {
    try {
      await deleteRepos([id]);
      message.success("删除成功");
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  return (
    <>
      <h2 className="page-title">代码源</h2>
      <p className="page-desc">接入 GitHub / Gitee / GitLab，Token 加密存储，列表只回掩码。</p>

      <Space style={{ marginBottom: 12 }}>
        {can("thops:repo:save") && (
          <Button type="primary" icon={<Plus size={14} />} onClick={openCreate}>
            新增代码源
          </Button>
        )}
      </Space>

      <Table<RepoVO>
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
          { title: "名称", dataIndex: "name" },
          {
            title: "类型",
            dataIndex: "type",
            width: 100,
            render: (value: number) => <Tag color="blue">{REPO_TYPES.find((item) => item.value === value)?.label}</Tag>,
          },
          { title: "地址", dataIndex: "url", ellipsis: true },
          { title: "Token", dataIndex: "tokenMask", width: 120 },
          { title: "默认分支", dataIndex: "defaultBranch", width: 130 },
          { title: "备注", dataIndex: "remark", ellipsis: true },
          {
            title: "操作",
            width: 140,
            render: (_, row) => (
              <Space>
                {can("thops:repo:save") && (
                  <Button size="small" type="text" icon={<Pencil size={14} />} onClick={() => openEdit(row)} />
                )}
                {can("thops:repo:deleted") && (
                  <Popconfirm title="删除该代码源？" onConfirm={() => void remove(row.id)}>
                    <Button size="small" type="text" danger icon={<Trash2 size={14} />} />
                  </Popconfirm>
                )}
              </Space>
            ),
          },
        ]}
      />

      <Modal
        title={editing ? "编辑代码源" : "新增代码源"}
        open={open}
        onCancel={() => setOpen(false)}
        confirmLoading={loading}
        onOk={() => void submit()}
        width={560}
        footer={(_, { OkBtn, CancelBtn }) => (
          <>
            <Button icon={<FlaskConical size={14} />} loading={testing} onClick={() => void testConnection()}>
              测试连接
            </Button>
            <CancelBtn />
            <OkBtn />
          </>
        )}
      >
        <Form form={form} layout="vertical" requiredMark={false}>
          <Form.Item name="id" hidden>
            <Input />
          </Form.Item>
          <Form.Item name="name" label="名称" rules={[{ required: true, message: "请输入名称" }]}>
            <Input placeholder="如 GitHub 主仓库" />
          </Form.Item>
          <Form.Item name="type" label="类型" rules={[{ required: true, message: "请选择类型" }]}>
            <Select options={REPO_TYPES} />
          </Form.Item>
          <Form.Item name="url" label="仓库地址" rules={[{ required: true, message: "请输入仓库地址" }]}>
            <Input placeholder="https://github.com/owner/repo.git" />
          </Form.Item>
          <Form.Item
            name="token"
            label="AccessToken"
            rules={editing ? [] : [{ required: true, message: "请输入 AccessToken" }]}
            extra={editing ? "留空表示不修改原 Token" : "Token 将加密存储"}
          >
            <Input.Password placeholder="ghp_xxx" />
          </Form.Item>
          <Form.Item name="defaultBranch" label="默认分支">
            <Input placeholder="main" />
          </Form.Item>
          <Form.Item name="remark" label="备注">
            <Input.TextArea rows={2} />
          </Form.Item>
        </Form>
      </Modal>
    </>
  );
}
