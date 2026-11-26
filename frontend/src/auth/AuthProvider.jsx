import { useCallback, useEffect, useMemo, useState } from 'react'
import { UNAUTHORIZED_EVENT } from '../api/client.js'
import * as api from '../api/odyssey.js'
import { AuthContext } from './authContext.js'

async function loadSession() {
  try {
    return { status: 'member', member: await api.fetchMe() }
  } catch {
    // 401(로그인 전) 이든 서버 미기동이든 로그인 화면을 보여준다.
    return { status: 'guest', member: null }
  }
}

export default function AuthProvider({ children }) {
  const [session, setSession] = useState({ status: 'loading', member: null })

  useEffect(() => {
    let alive = true
    loadSession().then((next) => alive && setSession(next))

    // 다른 API 호출이 401 을 받으면(세션 만료) 로그인 화면으로 돌아간다.
    const onUnauthorized = () => setSession({ status: 'guest', member: null })
    window.addEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
    return () => {
      alive = false
      window.removeEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
    }
  }, [])

  const login = useCallback(async (loginId, password) => {
    const member = await api.login(loginId, password)
    setSession({ status: 'member', member })
  }, [])

  const signup = useCallback(async (form) => {
    const member = await api.signup(form)
    setSession({ status: 'member', member })
  }, [])

  const logout = useCallback(async () => {
    try {
      await api.logout()
    } finally {
      setSession({ status: 'guest', member: null })
    }
  }, [])

  const value = useMemo(() => ({ ...session, login, signup, logout }), [session, login, signup, logout])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
