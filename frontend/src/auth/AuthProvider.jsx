import { useCallback, useEffect, useMemo, useState } from 'react'
import { UNAUTHORIZED_EVENT } from '../api/client.js'
import * as api from '../api/odyssey.js'
import { AuthContext } from './authContext.js'
import { connectionFailed, offlineAvailable, packagedAndroid, restoreOfflineAccount, setOfflineAccount } from '../offline/storage.js'

async function loadSession() {
  try {
    const options = offlineAvailable() ? { signal: AbortSignal.timeout(5000) } : undefined
    const member = await api.fetchMe(options)
    return { status: 'member', member }
  } catch (error) {
    if (connectionFailed(error)) {
      const member = await restoreOfflineAccount().catch(() => null)
      if (member) return { status: 'member', member, offline: true }
      if (packagedAndroid) return { status: 'guest', member: null, offline: true }
    }
    return { status: 'guest', member: null }
  }
}

/**
 * 로그인 상태와 로그인 팝업을 관리한다.
 * - 로그인 전에도 화면은 모두 보인다. (게스트)
 * - 추가·수정 같은 동작은 requireLogin() 으로 확인하고, 로그인 전이면 로그인 팝업을 연다.
 * - 사용 중 세션이 만료되면(401) 로그인 팝업을 연다.
 * @author seulgae
 * @version 1.1, 둘러보기 후 필요할 때 로그인
 * @see "authContext.js"
 */
export default function AuthProvider({ children }) {
  const [session, setSession] = useState({ status: 'loading', member: null })
  const [loginOpen, setLoginOpen] = useState(false)
  // 로그인 팝업 위쪽에 한 번 보여줄 안내 (세션 만료). 팝업을 닫거나 로그인하면 지운다.
  const [loginNotice, setLoginNotice] = useState(null)

  useEffect(() => {
    let alive = true
    loadSession().then((next) => {
      if (!alive) return
      setOfflineAccount(next.member, next.offline)
      setSession(next)
    })

    // 다른 API 호출이 401 을 받으면(세션 만료) 게스트로 바꾸고 로그인 팝업을 연다.
    const onUnauthorized = () => {
      alive = false
      setOfflineAccount(null)
      setSession({ status: 'guest', member: null })
      setLoginNotice('로그인이 만료되었습니다. 다시 로그인해 주세요.')
      setLoginOpen(true)
    }
    window.addEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
    return () => {
      alive = false
      window.removeEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
    }
  }, [])

  const login = useCallback(async (loginId, password) => {
    const member = await api.login(loginId, password)
    setOfflineAccount(member)
    setSession({ status: 'member', member })
    setLoginOpen(false)
    setLoginNotice(null)
  }, [])

  const signup = useCallback(async (form) => {
    const member = await api.signup(form)
    setOfflineAccount(member)
    setSession({ status: 'member', member })
    setLoginOpen(false)
    setLoginNotice(null)
  }, [])

  const logout = useCallback(async () => {
    setOfflineAccount(null)
    try {
      await api.logout()
    } finally {
      setSession({ status: 'guest', member: null })
    }
  }, [])

  const openLogin = useCallback(() => setLoginOpen(true), [])
  const closeLogin = useCallback(() => {
    setLoginOpen(false)
    setLoginNotice(null)
  }, [])

  const isMember = session.status === 'member'

  /** 로그인한 상태면 true. 아니면 로그인 팝업을 열고 false (동작을 멈추게 한다). */
  const requireLogin = useCallback(() => {
    if (isMember) return true
    setLoginOpen(true)
    return false
  }, [isMember])

  const value = useMemo(
    () => ({ ...session, isMember, login, signup, logout, loginOpen, loginNotice, openLogin, closeLogin, requireLogin }),
    [session, isMember, login, signup, logout, loginOpen, loginNotice, openLogin, closeLogin, requireLogin],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
