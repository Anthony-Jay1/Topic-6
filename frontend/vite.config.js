import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// The dev server proxies /api to the Spring Boot backend so that, during
// development, the browser talks to a single origin (http://localhost:5173).
// This keeps session cookies (JSESSIONID) and CSRF cookies working without any
// cross-origin configuration.
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true
      }
    }
  }
})
