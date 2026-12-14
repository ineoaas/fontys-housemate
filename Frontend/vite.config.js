import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    // Send API calls to the Spring Boot backend, so we don't need CORS
    proxy: {
      '/houses': 'http://localhost:8080',
      '/users': 'http://localhost:8080',
      '/sessions': 'http://localhost:8080',
      // ws: true forwards WebSocket connections
      '/ws': { target: 'ws://localhost:8080', ws: true },
    },
  },
  // Component tests (Vitest + React Testing Library), run with `npm test`
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.js'],
    coverage: {
      provider: 'v8',
      include: ['src/**/*.{js,jsx}'],
      exclude: ['src/main.jsx', 'src/test/**', 'src/**/*.test.{js,jsx}'],
      // lcov is the format SonarQube Cloud reads, html is for looking at it yourself: coverage/index.html
      reporter: ['text', 'html', 'lcov'],
    },
  },
})
