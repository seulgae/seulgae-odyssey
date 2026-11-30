import { useCallback, useEffect, useMemo, useState } from 'react'
import { UNAUTHORIZED_EVENT } from '../api/client.js'
import * as api from '../api/odyssey.js'
import { kakaoRedirectNotice } from '../features/auth/kakaoLogin.js'
import { disablePushOnThisDevice, refreshPushToken } from '../features/notification/pushClient.js'
import { AuthContext } from './authContext.js'

async function loadSession() {
  try {
    return { status: 'member', member: await api.fetchMe() }
  } catch {
    // 401(로그인 전) 이든 서버 미기동이든 둘러보기(게스트)로 시작한다.
    return { status: 'guest', member: null }
  }
}

/**
 * 로그인 상태와 로그인 팝업을 관리한다.
 * - 로그인 전에도 화면은 모두 보인다. (게스트)
 * - 추가·수정 같은 동작은 requireLogin() 으로 확인하고, 로그인 전이면 로그인 팝업을 연다.
 * - 카카오 로그인이 실패해 돌아왔거나, 사용 중 세션이 만료되면(401) 로그인 팝업을 연다.
 * @author seulgae
 * @version 1.1, 둘러보기 후 필요할 때 로그인
 * @see "authContext.js"
 */
export default function AuthProvider({ children }) {
  const [session, setSession] = useState({ status: 'loading', member: null })
  const [loginOpen, setLoginOpen] = useState(kakaoRedirectNotice === 'kakao-failed')
  // 로그인 팝업 위쪽에 한 번 보여줄 안내 (카카오 실패, 세션 만료). 팝업을 닫거나 로그인하면 지운다.
  const [loginNotice, setLoginNotice] = useState(
    kakaoRedirectNotice === 'kakao-failed' ? '카카오 로그인에 실패했습니다. 다시 시도하거나 아이디로 로그인해 주세요.' : null)

  useEffect(() => {
    let alive = true
    loadSession().then((next) => alive && setSession(next))

    // 다른 API 호출이 401 을 받으면(세션 만료) 게스트로 바꾸고 로그인 팝업을 연다.
    const onUnauthorized = () => {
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
    setSession({ status: 'member', member })
    setLoginOpen(false)
    setLoginNotice(null)
  }, [])

  const signup = useCallback(async (form) => {
    const member = await api.signup(form)
    setSession({ status: 'member', member })
    setLoginOpen(false)
    setLoginNotice(null)
  }, [])

  const logout = useCallback(async () => {
    try {
      // 로그아웃 전에 이 기기의 푸시 등록을 해제한다 (다른 계정 알림이 오지 않도록)
      await disablePushOnThisDevice()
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

  // 로그인 상태가 되면, 이전에 이 기기를 푸시에 등록했던 경우 바뀐 토큰을 갱신한다
  useEffect(() => {
    if (isMember) refreshPushToken()
  }, [isMember])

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
