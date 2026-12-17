import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  // The backend allows http://localhost:5173 by default (FRONTEND_URL), so keep this port fixed.
  server: { port: 5173, strictPort: true },
})
