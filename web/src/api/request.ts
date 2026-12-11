import axios, { AxiosError, type AxiosRequestConfig } from "axios";
import { message } from "antd";
import type { ApiResponse } from "@/types/common";
import { authStorage, tokenStorage } from "@/utils/storage";

export class ApiError extends Error {
  readonly code?: number;
  readonly status?: number;
  /** 业务错误也可能带数据（如 40006 会返回已创建的发布单id） */
  readonly data?: unknown;

  constructor(text: string, code?: number, status?: number, data?: unknown) {
    super(text);
    this.name = "ApiError";
    this.code = code;
    this.status = status;
    this.data = data;
  }
}

const SUCCESS = 200;

const client = axios.create({
  baseURL: import.meta.env.VITE_API_BASE ?? "",
  timeout: 15000,
});

client.interceptors.request.use((config) => {
  const token = tokenStorage.get();
  if (token) {
    // 令牌头名称与认证服务返回的 tokenHeader 一致
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

let redirecting = false;

client.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiResponse<unknown>>) => {
    if (error.response?.status === 401) {
      tokenStorage.clear();
      authStorage.clear();
      if (!redirecting && !location.pathname.startsWith("/login")) {
        redirecting = true;
        location.replace(`/login?redirect=${encodeURIComponent(location.pathname)}`);
      }
      return Promise.reject(new ApiError("登录已过期，请重新登录", 401, 401));
    }
    const text = error.response?.data?.msg ?? error.message ?? "请求失败";
    return Promise.reject(
      new ApiError(text, error.response?.data?.code, error.response?.status, error.response?.data?.data),
    );
  },
);

function unwrap<T>(payload: ApiResponse<T>): T {
  if (payload.code !== SUCCESS) {
    throw new ApiError(payload.msg, payload.code, undefined, payload.data);
  }
  return payload.data;
}

export async function get<T>(url: string, params?: Record<string, unknown>, config?: AxiosRequestConfig): Promise<T> {
  const response = await client.get<ApiResponse<T>>(url, { params, ...config });
  return unwrap(response.data);
}

export async function post<T>(
  url: string,
  data?: unknown,
  params?: Record<string, unknown>,
  config?: AxiosRequestConfig,
): Promise<T> {
  const response = await client.post<ApiResponse<T>>(url, data ?? {}, { params, ...config });
  return unwrap(response.data);
}

/** 下载文件：后端直接写二进制流 */
export async function download(url: string, data?: unknown): Promise<Blob> {
  const response = await client.post(url, data ?? {}, { responseType: "blob", timeout: 120000 });
  return response.data as Blob;
}

/** GET 下载文件 */
export async function downloadGet(url: string, params?: Record<string, unknown>): Promise<Blob> {
  const response = await client.get(url, { params, responseType: "blob", timeout: 120000 });
  return response.data as Blob;
}

/** 统一兜底提示：业务代码只处理成功分支 */
export function notifyError(error: unknown): void {
  const text = error instanceof Error ? error.message : "请求失败";
  message.error(text);
}
