import { useCallback, useEffect, useState } from "react";
import { App, Button, Form, Input } from "antd";
import { Lock, RefreshCw, User } from "lucide-react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { fetchCaptcha, login } from "@/api/auth";
import { notifyError } from "@/api/request";
import { useAuthStore } from "@/stores/auth";

interface LoginForm {
  account: string;
  password: string;
  captcha: string;
}

export default function LoginPage() {
  const { message } = App.useApp();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const setAuth = useAuthStore((state) => state.setAuth);
  const [captchaImg, setCaptchaImg] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const reloadCaptcha = useCallback(async () => {
    try {
      setCaptchaImg(await fetchCaptcha());
    } catch (error) {
      notifyError(error);
    }
  }, []);

  useEffect(() => {
    void reloadCaptcha();
  }, [reloadCaptcha]);

  const onFinish = async (values: LoginForm) => {
    setSubmitting(true);
    try {
      const info = await login({ grantType: "captcha", account: values.account, password: values.password }, values.captcha);
      setAuth(info);
      message.success(`欢迎回来，${info.nickname || info.account}`);
      navigate(params.get("redirect") || "/dashboard", { replace: true });
    } catch (error) {
      notifyError(error);
      // 验证码一次性有效，失败后必须换一张
      await reloadCaptcha();
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="login-page">
      <div className="login-card">
        <div className="login-brand">
          <h1>THOPS</h1>
          <p>企业级 CI/CD 平台 · 研发效能控制台</p>
        </div>
        <Form<LoginForm> layout="vertical" onFinish={onFinish} requiredMark={false} size="large">
          <Form.Item name="account" label="账号" rules={[{ required: true, message: "请输入账号" }]}>
            <Input prefix={<User size={15} />} placeholder="admin" autoComplete="username" />
          </Form.Item>
          <Form.Item name="password" label="密码" rules={[{ required: true, message: "请输入密码" }]}>
            <Input.Password prefix={<Lock size={15} />} placeholder="请输入密码" autoComplete="current-password" />
          </Form.Item>
          <Form.Item label="验证码" required>
            <div className="login-captcha">
              <Form.Item name="captcha" noStyle rules={[{ required: true, message: "请输入验证码" }]}>
                <Input maxLength={4} placeholder="4 位字符" />
              </Form.Item>
              {captchaImg ? (
                <img src={captchaImg} alt="验证码" onClick={() => void reloadCaptcha()} />
              ) : (
                <Button icon={<RefreshCw size={14} />} onClick={() => void reloadCaptcha()}>
                  刷新
                </Button>
              )}
            </div>
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={submitting}>
            登 录
          </Button>
        </Form>
      </div>
    </div>
  );
}
