import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// 배포에서는 CloudFront가 /guardian/* 를 이 앱으로, /api/* 를 백엔드로 보낸다 (02-design §4.1).
// 로컬에서는 같은 역할을 Vite proxy가 한다. 앱 코드는 상대 경로 /api 만 쓴다.
export default defineConfig({
  base: '/guardian/',
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
});
