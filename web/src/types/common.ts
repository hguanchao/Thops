/** 后端统一响应体，对应 com.th.common.core.http.R */
export interface ApiResponse<T> {
  code: number;
  data: T;
  msg: string;
}

/** 分页结果，对应 MyBatis-Plus 的 IPage */
export interface PageResult<T> {
  records: T[];
  total: number;
  current: number;
  size: number;
  pages: number;
}

/** 分页查询入参基类，对应后端 Query */
export interface PageQuery {
  current?: number;
  size?: number;
  orders?: { column: string; asc: boolean }[];
}

/** 登录返回，对应 com.th.common.security.model.AuthInfo */
export interface AuthInfo {
  userId: string;
  tenantId: string;
  account: string;
  nickname: string;
  avatar?: string;
  isSuper: number;
  tokenHeader: string;
  tokenPrefix: string;
  accessToken: string;
  permissions: AuthPerm[];
}

export interface AuthPerm {
  /** 权限标识，如 thops:pipeline:save */
  perms?: string;
  [key: string]: unknown;
}

/** 登录入参，对应 com.th.auth.model.dto.LoginDTO */
export interface LoginBody {
  grantType: "password" | "captcha";
  account: string;
  password: string;
  tenantId?: string;
}
