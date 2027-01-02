import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'
import { readFileSync } from 'node:fs'
import { createHash } from 'node:crypto'

function researchOfflineWorker() {
  return {
    name: 'research-offline-worker',
    apply: 'build',
    enforce: 'post',
    generateBundle(_options, bundle) {
      const assets = Object.keys(bundle).filter((name) => /\.(css|js)$/.test(name)).sort()
      const worker = readFileSync(new URL('./src/offline/worker.js', import.meta.url), 'utf8')
      const version = createHash('sha256').update(worker + assets.join('\n')).digest('hex').slice(0, 16)
      this.emitFile({
        type: 'asset', fileName: 'research-offline.js',
        source: `const SHELL_VERSION = ${JSON.stringify(version)};\nconst SHELL_ASSETS = ${JSON.stringify(assets.map((name) => '/' + name))};\n${worker}`,
      })
    },
  }
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), researchOfflineWorker()],
  server: {
    // 로컬 인터페이스에만 바인딩한다. (같은 네트워크의 다른 기기에서 접근 불가)
    host: '127.0.0.1',
    port: 5173,
    // 포트가 사용 중이면 다른 포트로 넘어가지 않고 실패한다.
    strictPort: true,
    proxy: {
      // 브라우저 → Vite(5173) /api/* → Spring Boot(8080) /api/*
      // 브라우저 입장에서는 같은 Origin 요청이므로 CORS 설정이 필요 없다.
      '/api': {
        target: 'http://127.0.0.1:8080',
      },
    },
  },
})
