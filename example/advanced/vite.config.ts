import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  // (WO-222) The plugin is linked from ../.., so its own import of @capacitor/core would resolve from the plugin's
  // node_modules (its devDependencies: Capacitor 9) and bundle a second core. Use the app's.
  resolve: {
    dedupe: ['@capacitor/core'],
  },
  server: {
    host: '0.0.0.0',
    port: 8100,
  },
  build: {
    outDir: 'dist',
    minify: false,
    emptyOutDir: false,
  },
});
