/**
 * Fetch API 기반 최소 HTTP 클라이언트.
 * 모든 요청은 상대 경로(/api/...)로 보낸다.
 * - 개발: Vite 개발 서버가 /api 를 Spring Boot(127.0.0.1:8080)로 Proxy
 * - 운영(예정): Nginx가 같은 Origin에서 /api 를 백엔드로 Reverse Proxy
 */
export async function apiGet(path, { signal } = {}) {
  const response = await fetch(path, {
    method: 'GET',
    headers: { Accept: 'application/json' },
    signal,
  })

  if (!response.ok) {
    throw new Error(`HTTP ${response.status}`)
  }
  return response.json()
}
