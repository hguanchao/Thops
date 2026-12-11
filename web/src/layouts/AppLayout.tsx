import { useEffect, useState, type ReactNode } from "react";
import { App, Avatar, Dropdown, Menu, Tag } from "antd";
import type { MenuProps } from "antd";
import { LayoutDashboard, LogOut, Workflow } from "lucide-react";
import { NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { logout } from "@/api/auth";
import { useAuthStore } from "@/stores/auth";

const MENUS: { key: string; label: string; icon: ReactNode }[] = [
  { key: "/dashboard", label: "工作台", icon: <LayoutDashboard size={15} /> },
  { key: "/pipeline/design", label: "流水线编排", icon: <Workflow size={15} /> },
];

export default function AppLayout() {
  const { message } = App.useApp();
  const navigate = useNavigate();
  const location = useLocation();
  const user = useAuthStore((state) => state.user);
  const clear = useAuthStore((state) => state.clear);
  const [selected, setSelected] = useState<string[]>([]);

  useEffect(() => {
    const hit = MENUS.find((menu) => location.pathname.startsWith(menu.key));
    setSelected(hit ? [hit.key] : []);
  }, [location.pathname]);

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
          items={MENUS.map((menu) => ({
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
