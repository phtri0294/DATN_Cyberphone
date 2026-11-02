// CyberPhone | Task: S2-09 | Owner theo roadmap: Sang | Chức năng: dev proxy to Spring Boot.
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
export default defineConfig({
  plugins: [vue()],
  server: { port: 5173, proxy: { '/api': 'http://localhost:8080' } }
})
