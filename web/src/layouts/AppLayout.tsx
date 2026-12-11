import { useEffect, useMemo, useState, type ReactNode } from "react";
import { App, Avatar, Dropdown, Menu, Tag } from "antd";
import type { MenuProps } from "antd";
import {
  BarChart3,
  Bell,
  Boxes,
  FolderKanban,
  GitBranch,
  ListChecks,
  LayoutDashboard,
  LogOut,
  Package,
  PlayCircle,
  Rocket,
  Server,
  Settings,
  Workflow,
} from "lucide-react";
import { NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { logout } from "@/api/auth";
import { usePermission } from "@/hooks/usePermission";
import { useAuthStore } from "@/stores/auth";

interface MenuItem {
  key: string;
  label: string;
  icon: ReactNode;
  perm?: string;
}

const MENUS: MenuItem[] = [
  { key: "/dashboard", label: "工作台", icon: <LayoutDashboard size={15} /> },
  { key: "/repos", label: "代码源", icon: <GitBranch size={15} />, perm: "thops:repo:pageList" },
  { key: "/projects", label: "项目", icon: <FolderKanban size={15} />, perm: "thops:project:pageList" },
  { key: "/apps", label: "应用", icon: <Boxes size={15} />, perm: "thops:app:pageList" },
  { key: "/pipelines", label: "流水线", icon: <Workflow size={15} />, perm: "thops:pipeline:pageList" },
  { key: "/runs", label: "运行", icon: <PlayCircle size={15} />, perm: "thops:run:pageList" },
  { key: "/artifacts", label: "制品", icon: <Package size={15} />, perm: "thops:artifact:pageList" },
  { key: "/releases", label: "发布", icon: <Rocket size={15} />, perm: "thops:release:pageList" },
  { key: "/approvals", label: "审批", icon: <ListChecks size={15} />, perm: "thops:approval:pageList" },
  { key: "/envs", label: "环境与变量", icon: <Server size={15} />, perm: "thops:env:pageList" },
  { key: "/insight", label: "统计与审计", icon: <BarChart3 size={15} />, perm: "thops:insight:stat" },
  { key: "/settings/notify", label: "通知与集成", icon: <Bell size={15} />, perm: "thops:notify:pageList" },
  { key: "/system", label: "系统管理", icon: <Settings size={15} />, perm: "system:user:pageList" },
];

export default function AppLayout() {
  const { message } = App.useApp();
  const navigate = useNavigate();
  const location = useLocation();
  const user = useAuthStore((state) => state.user);
  const clear = useAuthStore((state) => state.clear);
  const { can } = usePermission();
  const [selected, setSelected] = useState<string[]>([]);

  const menus = useMemo(() => MENUS.filter((menu) => !menu.perm || can(menu.perm)), [can]);

  useEffect(() => {
    const hit = [...menus]
      .sort((a, b) => b.key.length - a.key.length)
      .find((menu) => location.pathname === menu.key || location.pathname.startsWith(`${menu.key}/`));
    setSelected(hit ? [hit.key] : []);
  }, [location.pathname, menus]);

  const handleLogout = async () => {
    try {
      await logout();
    } catch {
      // 令牌可能已失效，退出流程不因接口失败中断
    } finally {
      clear();
      message.success("已退出登录");
      navigate("/login", { replace: true });
    }
  };

  const userMenu: MenuProps["items"] = [
    { key: "logout", label: "退出登录", icon: <LogOut size={14} />, onClick: () => void handleLogout() },
  ];

  return (
    <div className="app-shell">
      <aside className="app-sider">
        <div className="app-logo">THOPS</div>
        <Menu
          mode="inline"
          selectedKeys={selected}
          style={{ borderInlineEnd: "none" }}
          items={menus.map((menu) => ({
            key: menu.key,
            icon: menu.icon,
            label: <NavLink to={menu.key}>{menu.label}</NavLink>,
          }))}
        />
      </aside>
      <div className="app-main">
        <header className="app-header">
          <span style={{ color: "var(--th-text-muted)", fontSize: 13 }}>研发效能平台</span>
          <Dropdown menu={{ items: userMenu }} placement="bottomRight">
            <span style={{ display: "inline-flex", alignItems: "center", gap: 8, cursor: "pointer" }}>
              <Avatar size={26} src={user?.avatar}>
                {(user?.nickname ?? user?.account ?? "U").slice(0, 1).toUpperCase()}
              </Avatar>
              <span style={{ fontSize: 13 }}>{user?.nickname ?? user?.account}</span>
              {user?.isSuper === 1 && <Tag color="green">超管</Tag>}
            </span>
          </Dropdown>
        </header>
        <main className="app-content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
