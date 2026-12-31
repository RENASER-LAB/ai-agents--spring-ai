import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

/** Solo la maqueta: sin proxy, para que nunca pueda hablar con un backend. */
export default defineConfig({
  plugins: [react(), tailwindcss()],
  cacheDir: '.vite',
  resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) }, dedupe: ['react', 'react-dom'] },
  server: { port: 5190, strictPort: true, host: '127.0.0.1', open: false },
  build: { outDir: 'dist-maqueta', assetsInlineLimit: 10_000_000, cssCodeSplit: false, modulePreload: false, rollupOptions: { input: 'maqueta.html', output: { inlineDynamicImports: true } } },
})
