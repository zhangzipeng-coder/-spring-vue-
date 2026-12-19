import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

const stripOrigin = proxy => proxy.on('proxyReq', proxyReq => proxyReq.removeHeader('origin'))

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    host: '0.0.0.0',
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true, configure: stripOrigin },
      '/uploads': { target: 'http://localhost:8080', changeOrigin: true, configure: stripOrigin }
    }
  },
  build: {
    outDir: 'dist',
    chunkSizeWarningLimit: 1200
  }
})
