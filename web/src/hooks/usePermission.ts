import { useCallback, useMemo } from "react";
import type { AuthPerm } from "@/types/common";
import { useAuthStore } from "@/stores/auth";

function flatten(perms: AuthPerm[] | undefined, result: string[] = []): string[] {
  if (!perms) {
    return result;
  }
  for (const perm of perms) {
    if (perm.perms) {
      result.push(perm.perms);
    }
    const children = (perm as { children?: AuthPerm[] }).children;
    if (children?.length) {
      flatten(children, result);
    }
  }
  return result;
}

/** 权限只控显隐，后端注解仍是最终边界 */
export function usePermission() {
  const user = useAuthStore((state) => state.user);
  const held = useMemo(() => flatten(user?.permissions), [user]);

  const can = useCallback(
    (perm: string): boolean => {
      if (!user) {
        return false;
      }
      if (user.isSuper === 1) {
        return true;
      }
      return held.some((item) => {
        const left = item.split(":");
        const right = perm.split(":");
        if (left.length !== right.length) {
          return false;
        }
        return left.every((segment, index) => segment === "*" || segment === right[index]);
      });
    },
    [held, user],
  );

  return useMemo(() => ({ can }), [can]);
}
