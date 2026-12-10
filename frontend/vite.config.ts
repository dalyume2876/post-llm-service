import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
      proxy: {
          '/api': { // api로 시작하는 요청 전달
              target: 'http://localhost:8080', //전달 서버 주소
              rewrite: (path) => path.replace(/^\/api/, ''), //전달 직전 경오 앞 /api를 지움. spring 등록 경로가 모두 api로 시작하는게 아니기 때문.
              },
          },
      },
})
