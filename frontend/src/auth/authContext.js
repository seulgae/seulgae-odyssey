import { createContext, useContext } from 'react'

/**
 * 로그인 상태
 * - status: 'loading' | 'guest' | 'member'
 * - member: { memberId, loginId, nickname } | null
 */
export const AuthContext = createContext(null)

export function useAuth() {
  const value = useContext(AuthContext)
  if (!value) throw new Error('useAuth 는 AuthProvider 안에서만 사용할 수 있습니다.')
  return value
}
