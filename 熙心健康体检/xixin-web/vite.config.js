import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 后端接口在 8091，前端开发服务器 5173，通过代理转发 /api 等路径
export default defineConfig({
  // 部署到后端静态目录时用 VITE_BASE=/web/ 构建（资源前缀与访问路径一致）；本地开发保持默认 /
  base: process.env.VITE_BASE || '/',
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://localhost:8091', changeOrigin: true },
      '/user': { target: 'http://localhost:8091', changeOrigin: true },
      '/doctor': { target: 'http://localhost:8091', changeOrigin: true },
      '/admin': { target: 'http://localhost:8091', changeOrigin: true },
      '/package': { target: 'http://localhost:8091', changeOrigin: true },
      '/appointment': { target: 'http://localhost:8091', changeOrigin: true },
      '/report': { target: 'http://localhost:8091', changeOrigin: true },
      '/pay': { target: 'http://localhost:8091', changeOrigin: true },
      '/health': { target: 'http://localhost:8091', changeOrigin: true }
    }
  },
  build: { outDir: 'dist' }
})
