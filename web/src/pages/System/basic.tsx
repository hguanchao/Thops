import { useEffect, useState } from "react";
import { App, Button, Card, Form, Input, InputNumber, Modal, Popconfirm, Select, Space, Table, Tabs, Tag, type TableProps } from "antd";
import { Pencil, Plus, Trash2 } from "lucide-react";
import { deleted, pageList, save, type SystemResource } from "@/api/system";
import { notifyError } from "@/api/request";

type Row = Record<string, any>;

const TABS: Array<{ key: SystemResource; label: string }> = [
  { key: "dept", label: "部门" },
  { key: "post", label: "岗位" },
  { key: "dict", label: "字典" },
  { key: "config", label: "参数" },
  { key: "tenant", label: "租户" },
];

export default function BasicDataTabs() {
  const { message } = App.useApp();
  const [active, setActive] = useState<SystemResource>("dept");
  const [rows, setRows] = useState<Row[]>([]);
  const [loading, setLoading] = useState(false);
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<Row>();
  const [form] = Form.useForm();

  const load = async (resource = active) => {
    setLoading(true);
    try {
      const page = await pageList<Row>(resource, { current: 1, size: 100 });
      setRows(page.records);
    } catch (error) {
      notifyError(error);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load(active);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [active]);

  const openForm = (row?: Row) => {
    setEditing(row);
    form.resetFields();
    form.setFieldsValue(row ?? { parentId: 0, sort: 1, status: 1, isInternal: 0 });
    setOpen(true);
  };

  const submit = async () => {
    const values = await form.validateFields();
    try {
      await save(active, { id: editing?.id, ...values });
      message.success("保存成功");
      setOpen(false);
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const remove = async (id: string) => {
    try {
      await deleted(active, [id]);
      message.success("删除成功");
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  return (
    <Card size="small" title="基础数据" style={{ marginTop: 16 }}>
      <Tabs
        activeKey={active}
        onChange={(key) => setActive(key as SystemResource)}
        items={TABS.map((tab) => ({
          key: tab.key,
          label: tab.label,
          children: (
            <>
              <Space style={{ marginBottom: 12 }}>
                <Button type="primary" icon={<Plus size={14} />} onClick={() => openForm()}>
                  新增
                </Button>
              </Space>
              <Table<Row>
                rowKey="id"
                size="small"
                loading={loading}
                dataSource={rows}
                pagination={false}
                columns={columns(tab.key, openForm, remove)}
              />
            </>
          ),
        }))}
      />
      <Modal title={`${TABS.find((item) => item.key === active)?.label ?? ""}${editing ? "编辑" : "新增"}`} open={open} onCancel={() => setOpen(false)} onOk={() => void submit()}>
        <Form form={form} layout="vertical" requiredMark={false}>
          {formFields(active)}
        </Form>
      </Modal>
    </Card>
  );
}

function columns(resource: SystemResource, onEdit: (row: Row) => void, onDelete: (id: string) => void): NonNullable<TableProps<Row>["columns"]> {
  const base: NonNullable<TableProps<Row>["columns"]> = [];
  if (resource === "dept") {
    base.push({ title: "编码", dataIndex: "code", width: 140 }, { title: "名称", dataIndex: "name" });
  } else if (resource === "post") {
    base.push({ title: "编码", dataIndex: "code", width: 140 }, { title: "名称", dataIndex: "name" });
  } else if (resource === "dict") {
    base.push({ title: "字典码", dataIndex: "code", width: 140 }, { title: "标签", dataIndex: "label" }, { title: "值", dataIndex: "value" });
  } else if (resource === "tenant") {
    base.push({ title: "编码", dataIndex: "code", width: 140 }, { title: "名称", dataIndex: "name" });
  } else {
    base.push({ title: "名称", dataIndex: "name" }, { title: "键名", dataIndex: "code" }, { title: "键值", dataIndex: "value" });
  }
  base.push(
    { title: "排序", dataIndex: "sort", width: 80 },
    {
      title: "状态",
      width: 90,
      render: (_: unknown, row: Row) =>
        resource === "config" ? (row.isInternal === 1 ? <Tag color="gold">内置</Tag> : "-") : row.status === 1 ? <Tag color="success">正常</Tag> : <Tag>停用</Tag>,
    },
    {
      title: "操作",
      width: 100,
      render: (_: unknown, row: Row) => (
        <Space>
          <Button size="small" type="text" icon={<Pencil size={14} />} onClick={() => onEdit(row)} />
          <Popconfirm title="确认删除？" onConfirm={() => onDelete(row.id)}>
            <Button size="small" type="text" danger icon={<Trash2 size={14} />} />
          </Popconfirm>
        </Space>
      ),
    },
  );
  return base;
}

function formFields(resource: SystemResource) {
  if (resource === "dept") {
    return (
      <>
        <Form.Item name="parentId" label="父部门id"><InputNumber style={{ width: "100%" }} /></Form.Item>
        <Form.Item name="code" label="部门编码" rules={[{ required: true }]}><Input /></Form.Item>
        <Form.Item name="name" label="部门名称" rules={[{ required: true }]}><Input /></Form.Item>
        <Form.Item name="sort" label="排序"><InputNumber style={{ width: "100%" }} /></Form.Item>
        <Form.Item name="status" label="状态"><Select options={[{ value: 1, label: "正常" }, { value: 0, label: "停用" }]} /></Form.Item>
      </>
    );
  }
  if (resource === "post") {
    return (
      <>
        <Form.Item name="code" label="岗位编码" rules={[{ required: true }]}><Input /></Form.Item>
        <Form.Item name="name" label="岗位名称" rules={[{ required: true }]}><Input /></Form.Item>
        <Form.Item name="sort" label="排序"><InputNumber style={{ width: "100%" }} /></Form.Item>
        <Form.Item name="status" label="状态"><Select options={[{ value: 1, label: "正常" }, { value: 0, label: "停用" }]} /></Form.Item>
      </>
    );
  }
  if (resource === "dict") {
    return (
      <>
        <Form.Item name="parentId" label="父字典id"><InputNumber style={{ width: "100%" }} /></Form.Item>
        <Form.Item name="code" label="字典码" rules={[{ required: true }]}><Input /></Form.Item>
        <Form.Item name="label" label="标签" rules={[{ required: true }]}><Input /></Form.Item>
        <Form.Item name="value" label="值"><Input /></Form.Item>
        <Form.Item name="sort" label="排序"><InputNumber style={{ width: "100%" }} /></Form.Item>
      </>
    );
  }
  if (resource === "tenant") {
    return (
      <>
        <Form.Item name="code" label="租户编码" rules={[{ required: true }]}><Input /></Form.Item>
        <Form.Item name="name" label="租户名称" rules={[{ required: true }]}><Input /></Form.Item>
        <Form.Item name="status" label="状态"><Select options={[{ value: 1, label: "正常" }, { value: 0, label: "停用" }]} /></Form.Item>
      </>
    );
  }
  return (
    <>
      <Form.Item name="name" label="参数名称" rules={[{ required: true }]}><Input /></Form.Item>
      <Form.Item name="code" label="参数键名" rules={[{ required: true }]}><Input /></Form.Item>
      <Form.Item name="value" label="参数值" rules={[{ required: true }]}><Input /></Form.Item>
      <Form.Item name="isInternal" label="系统内置"><Select options={[{ value: 1, label: "是" }, { value: 0, label: "否" }]} /></Form.Item>
    </>
  );
}
