import { get, post } from "@/api/request";
import type { PageQuery, PageResult } from "@/types/common";

/** 系统管理域资源，路径与后端 controller 的 @RequestMapping 一致 */
export type SystemResource = "user" | "dept" | "role" | "menu" | "post" | "dict" | "config" | "region" | "tenant";

const BASE = "/thops-system";

export function pageList<T>(resource: SystemResource, query: PageQuery): Promise<PageResult<T>> {
  return post<PageResult<T>>(`${BASE}/${resource}/pageList`, query);
}

export function treeList<T>(resource: SystemResource, query: Record<string, unknown> = {}): Promise<T[]> {
  return post<T[]>(`${BASE}/${resource}/treeList`, query);
}

export function detail<T>(resource: SystemResource, id: string): Promise<T> {
  return get<T>(`${BASE}/${resource}/detail`, { id });
}

export function save<T>(resource: SystemResource, data: T): Promise<string> {
  return post<string>(`${BASE}/${resource}/save`, data);
}

export function deleted(resource: SystemResource, ids: string[]): Promise<boolean> {
  return post<boolean>(`${BASE}/${resource}/deleted`, ids);
}
