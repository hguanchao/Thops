import type { AuthInfo } from "@/types/common";

const TOKEN_KEY = "thops-token";
const AUTH_KEY = "thops-auth";

/** 令牌单独存放：axios 拦截器直接读，避免与 zustand 循环依赖 */
export const tokenStorage = {
  get: (): string | null => localStorage.getItem(TOKEN_KEY),
  set: (token: string): void => localStorage.setItem(TOKEN_KEY, token),
  clear: (): void => localStorage.removeItem(TOKEN_KEY),
};

export const authStorage = {
  get: (): AuthInfo | null => {
    const raw = localStorage.getItem(AUTH_KEY);
    if (!raw) {
      return null;
    }
    try {
      return JSON.parse(raw) as AuthInfo;
    } catch {
      localStorage.removeItem(AUTH_KEY);
      return null;
    }
  },
  set: (info: AuthInfo): void => localStorage.setItem(AUTH_KEY, JSON.stringify(info)),
  clear: (): void => localStorage.removeItem(AUTH_KEY),
};
