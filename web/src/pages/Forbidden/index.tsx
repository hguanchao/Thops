import { Button, Result } from "antd";
import { useNavigate } from "react-router-dom";

export default function ForbiddenPage() {
  const navigate = useNavigate();
  return (
    <Result
      status="403"
      title="403"
      subTitle="没有访问该页面的权限，请联系管理员分配角色。"
      extra={
        <Button type="primary" onClick={() => navigate("/dashboard", { replace: true })}>
          返回工作台
        </Button>
      }
    />
  );
}
