import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: { '/api': { target: process.env.GEOSUS_API_TARGET ?? 'http://100.79.74.220:8080', ws: true } },
  },
})
