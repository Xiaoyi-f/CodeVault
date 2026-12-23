import { defineConfig, loadEnv } from "vite"
import vue from "@vitejs/plugin-vue"
import { fileURLToPath, URL } from "node:url"

// 代理地址仅供开发服务器读取，本机可切换 Docker 网关或独立后端
export default defineConfig(({ mode }) => {
  const { CODEVAULT_API_TARGET } = loadEnv(mode, process.cwd(), "CODEVAULT_API_TARGET")
  return {
    plugins: [vue()],
    resolve: {
      alias: {
        "@": fileURLToPath(new URL("./src", import.meta.url))
      }
    },
    server: {
      port: 5173, // 已占用时由 Vite 顺延
      proxy: {
        "/api": {
          target: CODEVAULT_API_TARGET || "http://127.0.0.1:8081", // 默认连接独立运行的后端
          changeOrigin: true
        }
      }
    }
  }
})
