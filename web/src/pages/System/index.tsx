import { useEffect, useState } from "react";
import { Alert, Card, Table, Tabs, Tag } from "antd";
import { pageList } from "@/api/system";
import { notifyError } from "@/api/request";
import type { PageResult } from "@/types/common";
import BasicDataTabs from "./basic";
import TreeDataTabs from "./tree";

interface UserRow {
  id: string;
  account: string;
  nickname?: string;
  status: number;
  isSuper: number;
  createTime?: string;
}

interface RoleRow {
  id: string;
  code: string;
  name: string;
  status: number;
  dataScope: number;
  remark?: string;
}

export default function SystemPage() {
  const [users, setUsers] = useState<UserRow[]>([]);
  const [userTotal, setUserTotal] = useState(0);
  const [roles, setRoles] = useState<RoleRow[]>([]);
  const [roleTotal, setRoleTotal] = useState(0);
  const [error, setError] = useState<string>();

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

  return (
    <>
      <h2 className="page-title">系统管理</h2>
      <p className="page-desc">用户、角色与菜单权限由 thops-system 提供；Thops 业务权限码为 thops:*。</p>

      {error && <Alert type="warning" message={error} style={{ marginBottom: 16 }} />}

      <Tabs
        items={[
          {
            key: "user",
            label: `用户（${userTotal}）`,
            children: (
              <Table<UserRow>
                rowKey="id"
                dataSource={users}
                pagination={false}
                columns={[
                  { title: "账号", dataIndex: "account" },
                  { title: "昵称", dataIndex: "nickname" },
                  { title: "超管", width: 80, render: (_, row) => (row.isSuper === 1 ? <Tag color="gold">是</Tag> : "-") },
                  { title: "状态", width: 90, render: (_, row) => (row.status === 1 ? <Tag color="success">正常</Tag> : <Tag>禁用</Tag>) },
                  { title: "创建时间", dataIndex: "createTime", width: 180 },
                ]}
              />
            ),
          },
          {
            key: "role",
            label: `角色（${roleTotal}）`,
            children: (
              <Table<RoleRow>
                rowKey="id"
                dataSource={roles}
                pagination={false}
                columns={[
                  { title: "角色编码", dataIndex: "code", width: 160 },
                  { title: "名称", dataIndex: "name" },
                  { title: "状态", width: 90, render: (_, row) => (row.status === 1 ? <Tag color="success">正常</Tag> : <Tag>停用</Tag>) },
                  { title: "数据范围", dataIndex: "dataScope", width: 110 },
                  { title: "职责描述", dataIndex: "remark" },
                ]}
              />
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
    </>
  );
}
