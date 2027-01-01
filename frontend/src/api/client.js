/**
 * Fetch API 기반 HTTP 클라이언트.
 * 모든 요청은 상대 경로(/api/...)로 보낸다.
 * - 개발: Vite 개발 서버가 /api 를 Spring Boot(127.0.0.1:8080)로 Proxy
 * - 운영(예정): Nginx가 같은 Origin에서 /api 를 백엔드로 Reverse Proxy
 *
 * 인증: 같은 Origin 의 HttpOnly 세션 쿠키 (JS 에서 접근 불가)
 * CSRF: 서버가 내려준 XSRF-TOKEN 쿠키 값을 변경 요청(POST/PUT/PATCH/DELETE)의 X-XSRF-TOKEN 헤더로 보낸다.
 */

export class ApiError extends Error {
  constructor(status, message, errors, details) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.errors = errors ?? {} // 필드별 검증 오류 { field: message }
    this.details = details ?? [] // 여러 건 오류 목록 (붙여넣기 등)
  }
}

/** 로그인이 풀렸을 때(401) 화면이 로그인 팝업으로 돌아가도록 알린다. */
export const UNAUTHORIZED_EVENT = 'odyssey:unauthorized'

/** 붙여넣기 등으로 여러 화면의 데이터가 바뀌었을 때 목록·대시보드가 다시 불러오도록 알린다. */
export const DATA_CHANGED_EVENT = 'odyssey:data-changed'

function readCookie(name) {
  const found = document.cookie.split('; ').find((row) => row.startsWith(`${name}=`))
  return found ? decodeURIComponent(found.slice(name.length + 1)) : null
}

async function ensureCsrfToken() {
  let token = readCookie('XSRF-TOKEN')
  if (!token) {
    await fetch('/api/v1/auth/csrf', { credentials: 'same-origin' })
    token = readCookie('XSRF-TOKEN')
  }
  return token
}

async function toApiError(response) {
  let message = `요청에 실패했습니다. (HTTP ${response.status})`
  let errors
  let details
  try {
    const body = await response.json()
    if (body?.detail) message = body.detail
    errors = body?.errors
    details = body?.details
  } catch {
    // 본문이 JSON 이 아니면 기본 메시지를 사용한다.
  }
  if (response.status === 401 && message.startsWith('요청에 실패')) {
    message = '로그인이 필요합니다.'
  }
  if (response.status === 403 && message.startsWith('요청에 실패')) {
    message = '요청이 거부되었습니다. 새로고침 후 다시 시도해 주세요.'
  }
  return new ApiError(response.status, message, errors, details)
}

/**
 * @param {string} method
 * @param {string} path
 * @param {{ body?: unknown, signal?: AbortSignal, silent401?: boolean, keepalive?: boolean }} [options]
 */
export async function apiRequest(method, path, { body, signal, silent401 = false, keepalive = false } = {}) {
  const headers = { Accept: 'application/json' }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (method !== 'GET') {
    const token = await ensureCsrfToken()
    if (token) headers['X-XSRF-TOKEN'] = token
  }

  const payload = body === undefined ? undefined : JSON.stringify(body)
  const response = await fetch(path, {
    method,
    headers,
    body: payload,
    keepalive: keepalive && (payload === undefined || new Blob([payload]).size <= 60_000),
    credentials: 'same-origin',
    signal,
  })

  if (!response.ok) {
    if (response.status === 401 && !silent401) {
      window.dispatchEvent(new Event(UNAUTHORIZED_EVENT))
    }
    throw await toApiError(response)
  }
  if (response.status === 204) return null
  // 등록 API는 201 응답에 본문을 생략할 수 있다.
  const result = await response.text()
  return result === '' ? null : JSON.parse(result)
}

export const apiGet = (path, options) => apiRequest('GET', path, options)
export const apiPost = (path, body) => apiRequest('POST', path, { body })
export const apiPut = (path, body) => apiRequest('PUT', path, { body })
export const apiPatch = (path, body) => apiRequest('PATCH', path, { body })
export const apiDelete = (path) => apiRequest('DELETE', path)
