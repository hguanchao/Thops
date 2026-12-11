import { useEffect, useState } from "react";
import { Alert, App, Button, Card, Form, Input, InputNumber, Modal, Popconfirm, Select, Space, Table, Tabs, Tag } from "antd";
import { Pencil, Plus, Trash2 } from "lucide-react";
import { deleted, pageList, save } from "@/api/system";
import { notifyError } from "@/api/request";
import type { PageResult } from "@/types/common";
import BasicDataTabs from "./basic";
import TreeDataTabs from "./tree";

interface UserRow {
  id: string;
  account: string;
  nickname?: string;
  email?: string;
  phone?: string;
  oauthId?: string;
  status: number;
  isSuper: number;
  deptId?: string;
  postId?: string;
  roleId?: string;
  createTime?: string;
}

interface RoleRow {
  id: string;
  code: string;
  name: string;
  status: number;
  dataScope: number;
  sort?: number;
  remark?: string;
}

export default function SystemPage() {
  const { message } = App.useApp();
  const [users, setUsers] = useState<UserRow[]>([]);
  const [userTotal, setUserTotal] = useState(0);
  const [roles, setRoles] = useState<RoleRow[]>([]);
  const [roleTotal, setRoleTotal] = useState(0);
  const [error, setError] = useState<string>();
  const [userOpen, setUserOpen] = useState(false);
  const [roleOpen, setRoleOpen] = useState(false);
  const [userEditing, setUserEditing] = useState<UserRow>();
  const [roleEditing, setRoleEditing] = useState<RoleRow>();
  const [userForm] = Form.useForm();
  const [roleForm] = Form.useForm();

  const load = async () => {
    try {
      const userPage: PageResult<UserRow> = await pageList<UserRow>("user", { current: 1, size: 20 });
      setUsers(userPage.records);
      setUserTotal(userPage.total);
      const rolePage: PageResult<RoleRow> = await pageList<RoleRow>("role", { current: 1, size: 20 });
      setRoles(rolePage.records);
      setRoleTotal(rolePage.total);
    } catch (err) {
      notifyError(err);
      setError("系统管理接口需要 system:user:pageList / system:role:pageList 权限，或当前账号无系统管理菜单。");
    }
  };

  useEffect(() => {
    void load();
  }, []);

  const openUser = (row?: UserRow) => {
    setUserEditing(row);
    userForm.resetFields();
    userForm.setFieldsValue(row ?? { status: 1, gender: 1 });
    setUserOpen(true);
  };

  const submitUser = async () => {
    const values = await userForm.validateFields();
    try {
      await save("user", { id: userEditing?.id, ...values });
      message.success("保存成功");
      setUserOpen(false);
      await load();
    } catch (err) {
      notifyError(err);
    }
  };

  const openRole = (row?: RoleRow) => {
    setRoleEditing(row);
    roleForm.resetFields();
    roleForm.setFieldsValue(row ?? { status: 1, sort: 1 });
    setRoleOpen(true);
  };

  const submitRole = async () => {
    const values = await roleForm.validateFields();
    try {
      await save("role", { id: roleEditing?.id, ...values });
      message.success("保存成功");
      setRoleOpen(false);
      await load();
    } catch (err) {
      notifyError(err);
    }
  };

  const remove = async (resource: "user" | "role", id: string) => {
    try {
      await deleted(resource, [id]);
      message.success("删除成功");
      await load();
    } catch (err) {
      notifyError(err);
    }
  };

  return (
    <>
      <h2 className="page-title">系统管理</h2>
      <p className="page-desc">用户、角色、菜单与基础数据由 thops-system 提供；Thops 业务权限码为 thops:*。</p>

      {error && <Alert type="warning" message={error} style={{ marginBottom: 16 }} />}

      <Tabs
        items={[
          {
            key: "user",
            label: `用户（${userTotal}）`,
            children: (
              <>
                <Space style={{ marginBottom: 12 }}>
                  <Button type="primary" icon={<Plus size={14} />} onClick={() => openUser()}>
                    新增用户
                  </Button>
                </Space>
                <Table<UserRow>
                  rowKey="id"
                  dataSource={users}
                  pagination={false}
                  columns={[
                    { title: "账号", dataIndex: "account", width: 140 },
                    { title: "昵称", dataIndex: "nickname" },
                    { title: "角色", dataIndex: "roleId", width: 120 },
                    { title: "部门", dataIndex: "deptId", width: 110 },
                    { title: "超管", width: 70, render: (_, row) => (row.isSuper === 1 ? <Tag color="gold">是</Tag> : "-") },
                    { title: "状态", width: 80, render: (_, row) => (row.status === 1 ? <Tag color="success">正常</Tag> : <Tag>禁用</Tag>) },
                    {
                      title: "操作",
                      width: 100,
                      render: (_, row) => (
                        <Space>
                          <Button size="small" type="text" icon={<Pencil size={14} />} onClick={() => openUser(row)} />
                          <Popconfirm title="删除该用户？" onConfirm={() => void remove("user", row.id)}>
                            <Button size="small" type="text" danger icon={<Trash2 size={14} />} />
                          </Popconfirm>
                        </Space>
                      ),
                    },
                  ]}
                />
              </>
            ),
          },
          {
            key: "role",
            label: `角色（${roleTotal}）`,
            children: (
              <>
                <Space style={{ marginBottom: 12 }}>
                  <Button type="primary" icon={<Plus size={14} />} onClick={() => openRole()}>
                    新增角色
                  </Button>
                </Space>
                <Table<RoleRow>
                  rowKey="id"
                  dataSource={roles}
                  pagination={false}
                  columns={[
                    { title: "角色编码", dataIndex: "code", width: 160 },
                    { title: "名称", dataIndex: "name" },
                    { title: "排序", dataIndex: "sort", width: 80 },
                    { title: "状态", width: 80, render: (_, row) => (row.status === 1 ? <Tag color="success">正常</Tag> : <Tag>停用</Tag>) },
                    { title: "数据范围", dataIndex: "dataScope", width: 100 },
                    { title: "职责描述", dataIndex: "remark" },
                    {
                      title: "操作",
                      width: 100,
                      render: (_, row) => (
                        <Space>
                          <Button size="small" type="text" icon={<Pencil size={14} />} onClick={() => openRole(row)} />
                          <Popconfirm title="删除该角色？" onConfirm={() => void remove("role", row.id)}>
                            <Button size="small" type="text" danger icon={<Trash2 size={14} />} />
                          </Popconfirm>
                        </Space>
                      ),
                    },
                  ]}
                />
              </>
            ),
          },
        ]}
      />

      <BasicDataTabs />
      <TreeDataTabs />

      <Card size="small" title="菜单与权限码" style={{ marginTop: 16 }}>
        <p style={{ color: "var(--th-text-muted)", margin: 0 }}>
          菜单数据在 sys_menu 维护，perms 使用 thops:&#123;资源&#125;:&#123;动作&#125;，与后端 @PreAuthorize 和前端的 can() 使用同一份标识。
        </p>
      </Card>

      <Modal title={userEditing ? "编辑用户" : "新增用户"} open={userOpen} onCancel={() => setUserOpen(false)} onOk={() => void submitUser()} width={560}>
        <Form form={userForm} layout="vertical" requiredMark={false}>
          <Form.Item name="account" label="账号" rules={[{ required: true }]}><Input disabled={Boolean(userEditing)} /></Form.Item>
          <Form.Item name="nickname" label="昵称" rules={[{ required: true }]}><Input /></Form.Item>
          {userEditing ? (
            <Form.Item name="password" label="密码（留空不修改）">
              <Input.Password />
            </Form.Item>
          ) : (
            <Alert type="info" showIcon message="新用户初始密码为 123456，创建后可在编辑中修改" style={{ marginBottom: 16 }} />
          )}
          <Form.Item name="email" label="邮箱"><Input /></Form.Item>
          <Form.Item name="phone" label="手机号"><Input /></Form.Item>
          <Form.Item name="oauthId" label="IM userid" extra="企微/钉钉 userid，用于应用成员通知"><Input /></Form.Item>
          <Form.Item name="deptId" label="部门id"><Input /></Form.Item>
          <Form.Item name="postId" label="岗位id"><Input /></Form.Item>
          <Form.Item name="roleId" label="角色id" extra="多个角色用逗号分隔"><Input /></Form.Item>
          <Form.Item name="status" label="状态"><Select options={[{ value: 1, label: "正常" }, { value: 0, label: "禁用" }]} /></Form.Item>
        </Form>
      </Modal>

      <Modal title={roleEditing ? "编辑角色" : "新增角色"} open={roleOpen} onCancel={() => setRoleOpen(false)} onOk={() => void submitRole()}>
        <Form form={roleForm} layout="vertical" requiredMark={false}>
          <Form.Item name="code" label="角色编码" rules={[{ required: true }]}><Input disabled={Boolean(roleEditing)} /></Form.Item>
          <Form.Item name="name" label="角色名称" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="sort" label="排序"><InputNumber style={{ width: "100%" }} /></Form.Item>
          <Form.Item name="status" label="状态"><Select options={[{ value: 1, label: "正常" }, { value: 0, label: "停用" }]} /></Form.Item>
          <Form.Item name="remark" label="职责描述"><Input.TextArea rows={3} /></Form.Item>
        </Form>
      </Modal>
    </>
  );
}
