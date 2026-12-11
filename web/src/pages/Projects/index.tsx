import { useEffect, useState } from "react";
import { App, Button, Form, Input, InputNumber, Modal, Popconfirm, Space, Table } from "antd";
import { Pencil, Plus, Trash2 } from "lucide-react";
import { deleteProjects, pageProjects, saveProject } from "@/api/devops";
import { notifyError } from "@/api/request";
import { usePermission } from "@/hooks/usePermission";
import type { ProjectVO } from "@/types/devops";

export default function ProjectsPage() {
  const { message } = App.useApp();
  const { can } = usePermission();
  const [rows, setRows] = useState<ProjectVO[]>([]);
  const [total, setTotal] = useState(0);
  const [current, setCurrent] = useState(1);
  const [size, setSize] = useState(10);
  const [loading, setLoading] = useState(false);
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<ProjectVO>();
  const [form] = Form.useForm();

  const load = async (page = current, pageSize = size) => {
    setLoading(true);
    try {
      const data = await pageProjects({ current: page, size: pageSize });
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
  }, []);

  const openForm = (row?: ProjectVO) => {
    setEditing(row);
    form.resetFields();
    form.setFieldsValue(row ?? { maxConcurrency: 5, maxArtifactMb: 1024 });
    setOpen(true);
  };

  const submit = async () => {
    const values = await form.validateFields();
    try {
      await saveProject({ id: editing?.id, ...values });
      message.success("保存成功");
      setOpen(false);
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const remove = async (id: string) => {
    try {
      await deleteProjects([id]);
      message.success("删除成功");
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  return (
    <>
      <h2 className="page-title">项目</h2>
      <p className="page-desc">项目承载并发配额与制品大小上限，应用与流水线按项目隔离。</p>

      <Space style={{ marginBottom: 12 }}>
        {can("thops:project:save") && (
          <Button type="primary" icon={<Plus size={14} />} onClick={() => openForm()}>
            新增项目
          </Button>
        )}
      </Space>

      <Table<ProjectVO>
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
          { title: "编码", dataIndex: "code", width: 160 },
          { title: "名称", dataIndex: "name" },
          { title: "并发配额", dataIndex: "maxConcurrency", width: 110 },
          { title: "制品上限(MB)", dataIndex: "maxArtifactMb", width: 130 },
          { title: "描述", dataIndex: "description", ellipsis: true },
          {
            title: "操作",
            width: 110,
            render: (_, row) => (
              <Space>
                {can("thops:project:save") && (
                  <Button size="small" type="text" icon={<Pencil size={14} />} onClick={() => openForm(row)} />
                )}
                {can("thops:project:deleted") && (
                  <Popconfirm title="删除该项目？" onConfirm={() => void remove(row.id)}>
                    <Button size="small" type="text" danger icon={<Trash2 size={14} />} />
                  </Popconfirm>
                )}
              </Space>
            ),
          },
        ]}
      />

      <Modal title={editing ? "编辑项目" : "新增项目"} open={open} onCancel={() => setOpen(false)} onOk={() => void submit()}>
        <Form form={form} layout="vertical" requiredMark={false}>
          <Form.Item name="code" label="项目编码" rules={[{ required: true, message: "请输入项目编码" }]}>
            <Input disabled={Boolean(editing)} />
          </Form.Item>
          <Form.Item name="name" label="项目名称" rules={[{ required: true, message: "请输入项目名称" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="maxConcurrency" label="并发配额">
            <InputNumber min={1} max={100} style={{ width: "100%" }} />
          </Form.Item>
          <Form.Item name="maxArtifactMb" label="制品大小上限(MB)">
            <InputNumber min={1} style={{ width: "100%" }} />
          </Form.Item>
          <Form.Item name="description" label="描述">
            <Input.TextArea rows={3} />
          </Form.Item>
        </Form>
      </Modal>
    </>
  );
}
