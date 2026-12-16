import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  build: {
    rollupOptions: {
      input: {
        main: 'index.html',
        login: 'login.html',
      },
    },
  },
  server: {
    port: 5173,
    strictPort: true,
    proxy: {
      '^/api/(auth|reports)(?=/|[?]|$)': 'http://localhost:8081',
      '^/api/matches(?=/|[?]|$)': 'http://localhost:8082',
      '^/api/recoveries(?=/|[?]|$)': 'http://localhost:8083',
    },
  },
})