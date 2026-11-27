import { createContext, useContext } from 'react'

/**
 * 로그인 상태
 * - status: 'loading' | 'guest' | 'member'
 * - member: { memberId, loginId, nickname, loginType } | null
 * - isMember: 로그인했는지
 * - loginOpen / openLogin / closeLogin: 로그인 팝업, loginNotice: 팝업 위쪽 안내 (카카오 실패·세션 만료)
 * - requireLogin(): 로그인했으면 true, 아니면 로그인 팝업을 열고 false
 */
export const AuthContext = createContext(null)

export function useAuth() {
  const value = useContext(AuthContext)
  if (!value) throw new Error('useAuth 는 AuthProvider 안에서만 사용할 수 있습니다.')
  return value
}
