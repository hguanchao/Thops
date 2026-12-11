import { fileURLToPath, URL } from "node:url";
import react from "@vitejs/plugin-react";
import { defineConfig } from "vite";

const GATEWAY = "http://127.0.0.1:9100";

export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: {
      "@": fileURLToPath(new URL("./src", import.meta.url)),
    },
  },
  server: {
    port: 5173,
    proxy: {
      // 网关按路径前缀路由，前缀即后端服务名
      "/thops-auth": { target: GATEWAY, changeOrigin: true },
      "/thops-system": { target: GATEWAY, changeOrigin: true },
      "/thops": { target: GATEWAY, changeOrigin: true },
    },
  },
});
