import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'
import process from 'node:process'
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const host = env.FRONT_HOST || '0.0.0.0'
  const proxy = { '/backend': { target: env.GATEWAY_PROXY_TARGET || 'http://localhost:8080', changeOrigin: false } }
  return { plugins: [react()], server: { host, port: 5173, strictPort: true, proxy },
    preview: { host, port: 5273, strictPort: true, proxy } }
})
