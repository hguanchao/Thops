import { create } from "zustand";
import type { AuthInfo } from "@/types/common";
import { authStorage, tokenStorage } from "@/utils/storage";

interface AuthState {
  token: string | null;
  user: AuthInfo | null;
  setAuth: (info: AuthInfo) => void;
  clear: () => void;
}

export const useAuthStore = create<AuthState>((set) => ({
  token: tokenStorage.get(),
  user: authStorage.get(),
  setAuth: (info) => {
    tokenStorage.set(info.accessToken);
    authStorage.set(info);
    set({ token: info.accessToken, user: info });
  },
  clear: () => {
    tokenStorage.clear();
    authStorage.clear();
    set({ token: null, user: null });
  },
}));
