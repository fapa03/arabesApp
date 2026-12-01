import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// En desarrollo el frontend y la API se ven como el mismo origen (proxy a Spring Boot),
// igual que en producción con CloudFront. Así la cookie de sesión y el CSRF funcionan igual.
export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
      '/actuator': 'http://localhost:8080',
    },
  },
})
