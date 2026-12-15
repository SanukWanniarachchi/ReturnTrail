
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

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
    proxy: {
      '/api/auth': 'http://localhost:8081',
      '/api/reports': 'http://localhost:8081',

      // Keep Sanuk's other proxy entries here
    },
  },
})



