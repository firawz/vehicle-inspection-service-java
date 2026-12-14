import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    // checklist.json lives in the backend resources (one copy for both apps).
    // Setting `allow` replaces Vite's default, so the project root is listed too.
    fs: { allow: ['.', '../backend/src/main/resources'] },
  },
})
