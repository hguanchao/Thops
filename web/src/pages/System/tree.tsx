import { useEffect, useState } from "react";
import { App, Button, Card, Form, Input, InputNumber, Modal, Popconfirm, Select, Space, Table, Tabs, Tag, type TableProps } from "antd";
import { Pencil, Plus, Trash2 } from "lucide-react";
import { deleted, save, treeList, type SystemResource } from "@/api/system";
import { notifyError } from "@/api/request";

type Row = Record<string, any>;

const MENU_TYPE: Record<number, string> = { 0: "目录", 1: "菜单", 2: "按钮" };

export default function TreeDataTabs() {
  const { message } = App.useApp();
  const [active, setActive] = useState<SystemResource>("menu");
  const [rows, setRows] = useState<Row[]>([]);
  const [loading, setLoading] = useState(false);
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<Row>();
  const [form] = Form.useForm();

  const load = async (resource = active) => {
    setLoading(true);
    try {
      setRows(await treeList<Row>(resource, {}));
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
    form.setFieldsValue(row ?? { parentId: 0, type: 1, isShow: 1, isFrame: 0, isCache: 1, status: 1, sort: 1 });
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
    <Card size="small" title="菜单与区域" style={{ marginTop: 16 }}>
      <Tabs
        activeKey={active}
        onChange={(key) => setActive(key as SystemResource)}
        items={[
          { key: "menu", label: "菜单" },
          { key: "region", label: "区域" },
        ].map((tab) => ({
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
                columns={columns(active, openForm, remove)}
              />
            </>
          ),
        }))}
      />
      <Modal title={`${active === "menu" ? "菜单" : "区域"}${editing ? "编辑" : "新增"}`} open={open} onCancel={() => setOpen(false)} onOk={() => void submit()}>
        <Form form={form} layout="vertical" requiredMark={false}>
          {active === "menu" ? menuFields() : regionFields()}
        </Form>
      </Modal>
    </Card>
  );
}

function columns(resource: SystemResource, onEdit: (row: Row) => void, onDelete: (id: string) => void): NonNullable<TableProps<Row>["columns"]> {
  const base: NonNullable<TableProps<Row>["columns"]> = [
    { title: "名称", dataIndex: resource === "menu" ? "name" : "name" },
  ];
  if (resource === "menu") {
    base.splice(0, 1,
      { title: "菜单", dataIndex: "name" },
      { title: "类型", width: 80, render: (_: unknown, row: Row) => MENU_TYPE[row.type] ?? row.type },
      { title: "路径", dataIndex: "path", width: 160 },
      { title: "权限码", dataIndex: "perms", width: 180 },
    );
  } else {
    base.splice(0, 1,
      { title: "区域", dataIndex: "name" },
      { title: "编码", dataIndex: "code", width: 160 },
    );
  }
  base.push(
    { title: "排序", dataIndex: "sort", width: 70 },
    { title: "状态", width: 80, render: (_: unknown, row: Row) => (row.status === 1 ? <Tag color="success">正常</Tag> : <Tag>停用</Tag>) },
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

function menuFields() {
  return (
    <>
      <Form.Item name="parentId" label="父菜单id"><InputNumber style={{ width: "100%" }} /></Form.Item>
      <Form.Item name="name" label="菜单名称" rules={[{ required: true }]}><Input /></Form.Item>
      <Form.Item name="type" label="菜单类型" rules={[{ required: true }]}>
        <Select options={[{ value: 0, label: "目录" }, { value: 1, label: "菜单" }, { value: 2, label: "按钮" }]} />
      </Form.Item>
      <Form.Item name="path" label="路由地址"><Input /></Form.Item>
      <Form.Item name="component" label="组件路径"><Input /></Form.Item>
      <Form.Item name="perms" label="权限标识"><Input placeholder="thops:resource:action" /></Form.Item>
      <Form.Item name="sort" label="排序"><InputNumber style={{ width: "100%" }} /></Form.Item>
      <Form.Item name="status" label="状态"><Select options={[{ value: 1, label: "正常" }, { value: 0, label: "停用" }]} /></Form.Item>
    </>
  );
}

function regionFields() {
  return (
    <>
      <Form.Item name="parentId" label="父级id"><InputNumber style={{ width: "100%" }} /></Form.Item>
      <Form.Item name="code" label="区域编码" rules={[{ required: true }]}><Input /></Form.Item>
      <Form.Item name="name" label="区域名称" rules={[{ required: true }]}><Input /></Form.Item>
      <Form.Item name="sort" label="排序"><InputNumber style={{ width: "100%" }} /></Form.Item>
      <Form.Item name="status" label="状态"><Select options={[{ value: 1, label: "正常" }, { value: 0, label: "停用" }]} /></Form.Item>
    </>
  );
}
