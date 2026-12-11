import { get, post } from "@/api/request";
import type { AuthInfo, LoginBody } from "@/types/common";

/** 图形验证码，返回 data:image/png;base64 的图片；码值按 IP 存 Redis，不回传 */
export async function fetchCaptcha(): Promise<string> {
  const data = await get<{ captcha: string }>("/thops-auth/1/captcha");
  return data.captcha;
}

/** 登录：grantType=captcha 时需带 Captcha-Code 头 */
export async function login(body: LoginBody, captchaCode?: string): Promise<AuthInfo> {
  return post<AuthInfo>("/thops-auth/login", body, undefined, {
    headers: captchaCode ? { "Captcha-Code": captchaCode } : undefined,
  });
}

export async function logout(): Promise<string> {
  return post<string>("/thops-auth/logout");
}
