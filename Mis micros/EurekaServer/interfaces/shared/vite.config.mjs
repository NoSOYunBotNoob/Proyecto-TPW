import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import { apiBridge } from './discovery.mjs';
export const createConfig = port => defineConfig({ plugins: [react(), apiBridge()], server: { host: 'localhost', port, strictPort: true }, preview: { host: 'localhost', port: port + 100, strictPort: true } });
