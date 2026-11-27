import { apiGet } from '../../api/client.js'

/**
 * 카카오 로그인 도우미.
 * 로그인은 서버가 카카오와 직접 주고받으므로, 프론트는 서버 주소로 이동만 하면 된다.
 *   /api/v1/auth/kakao/login → 카카오 동의 화면 → /api/v1/auth/kakao/callback → "/" 로 돌아옴
 */

export const KAKAO_LOGIN_URL = '/api/v1/auth/kakao/login'

/** 사용할 수 있는 로그인 방식 ({ kakao: boolean }). 실패하면 카카오 버튼을 숨긴다. */
export const fetchAuthProviders = () => apiGet('/api/v1/auth/providers').catch(() => ({ kakao: false }))

export function startKakaoLogin() {
  window.location.assign(KAKAO_LOGIN_URL)
}

/**
 * 카카오 콜백이 붙여 보낸 결과 표시(?login=kakao-failed, ?welcome=kakao)를 한 번만 읽고 주소창에서 지운다.
 * 모듈을 처음 불러올 때(첫 화면을 그리기 전) 실행되므로, 새로고침해도 같은 안내가 다시 뜨지 않는다.
 */
function consumeRedirectNotice() {
  const params = new URLSearchParams(window.location.search)
  const notice = params.get('login') === 'kakao-failed' ? 'kakao-failed' : params.get('welcome') === 'kakao' ? 'kakao-welcome' : null
  if (params.has('login') || params.has('welcome')) {
    params.delete('login')
    params.delete('welcome')
    const query = params.toString()
    window.history.replaceState(null, '', window.location.pathname + (query ? `?${query}` : '') + window.location.hash)
  }
  return notice
}

export const kakaoRedirectNotice = consumeRedirectNotice()
