import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

const backend = 'http://127.0.0.1:8081'

// https://vite.dev/config/
export default defineConfig({

  devtools: {
    // Remove this `apply` property to enable devtools for build as well
    apply: 'serve',
  },
  plugins: [react()],

  server: {
    proxy: {
      "/api": {
        target: backend,
        changeOrigin: true,
      },
      "/logout": {
        target: backend,
        changeOrigin: true,
      },
      "/css": {
        target: backend,
        changeOrigin: true,
      },
      "/images": {
        target: backend,
        changeOrigin: true,
      },
    },
  },


})
