import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      // 后端 context-path 本身就是 /api，这里不做 rewrite
      '/api': { target: 'http://localhost:8080', changeOrigin: true }
    }
  }
})
