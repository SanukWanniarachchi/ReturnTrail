import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  devtools: {
    // Remove this `apply` property to enable devtools for build as well
    apply: 'serve',
  },
  plugins: [react()],
  server: {
  proxy: {
    '/api/auth': 'http://localhost:8081',
    '/api/reports': 'http://localhost:8081',
  },
},
})
