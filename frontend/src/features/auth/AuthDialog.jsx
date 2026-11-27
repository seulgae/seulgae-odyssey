import { useRef, useState } from 'react'
import Alert from '@mui/material/Alert'
import ExploreRounded from '@mui/icons-material/ExploreRounded'
import ArrowBackRounded from '@mui/icons-material/ArrowBackRounded'
import VisibilityOutlined from '@mui/icons-material/VisibilityOutlined'
import VisibilityOffOutlined from '@mui/icons-material/VisibilityOffOutlined'
import { useAuth } from '../../auth/authContext.js'
import Logo from '../../components/common/Logo.jsx'
import useApiData from '../../hooks/useApiData.js'
import { fetchAuthProviders, startKakaoLogin } from './kakaoLogin.js'
import ArrowForwardRounded from '@mui/icons-material/ArrowForwardRounded'
import CloseRounded from '@mui/icons-material/CloseRounded'
import './auth-dialog.css'

const EMPTY = { loginId: '', password: '', passwordConfirm: '', nickname: '' }

/**
 * 모바일 화면에서 로그인과 계정 생성을 각각 독립된 양식으로 제공한다.
 * 카카오 로그인이 켜져 있으면 양식 위에 "카카오로 시작하기" 버튼을 둔다. (처음이면 자동 가입)
 * 로그인 팝업(LoginModal) 안에서 쓰이며, onClose 가 있으면 오른쪽 위에 닫기 버튼을 보여준다.
 * @author seulgae
 * @version 1.4, 인증 팝업 로고를 로그인으로 고정
 * @see "LoginModal"
 * @returns {React.JSX.Element} 인증 대화상자
 */
export default function AuthDialog({ onClose }) {
  const { login, signup, loginNotice } = useAuth()
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState(EMPTY)
  const [error, setError] = useState(loginNotice)
  const providers = useApiData(fetchAuthProviders)
  const kakaoEnabled = providers.data?.kakao === true
  const [fieldErrors, setFieldErrors] = useState({})
  const [submitting, setSubmitting] = useState(false)

  const [visible, setVisible] = useState(false)
  const title = useRef(null)
  const isSignup = mode === 'signup'

  /** 지정한 필드의 입력값을 갱신할 이벤트 핸들러를 반환한다. */
  const change = (field) => (event) => setForm((prev) => ({ ...prev, [field]: event.target.value }))

  /** 인증 방식을 변경하고 이전 양식의 오류를 지운다. */
  const switchMode = (next) => {
    setForm({ ...EMPTY, loginId: form.loginId })
    setVisible(false)
    title.current?.focus()
    setMode(next)
    setError(null)
    setFieldErrors({})
  }

  /** 현재 양식을 검증하고 선택한 인증 요청을 보낸다. */
  const submit = async (event) => {
    event.preventDefault()
    setError(null)
    setFieldErrors({})
    if (isSignup && form.password !== form.passwordConfirm) {
      setFieldErrors({ passwordConfirm: '비밀번호가 일치하지 않습니다.' })
      return
    }
    setSubmitting(true)
    try {
      if (isSignup) {
        await signup({ loginId: form.loginId.trim(), password: form.password, nickname: form.nickname.trim() })
      } else {
        await login(form.loginId.trim(), form.password)
      }
    } catch (e) {
      setError(e.message)
      setFieldErrors(e.errors ?? {})
      setSubmitting(false)
    }
  }

  /** 레이블과 오류 안내를 연결하고 비밀번호에는 표시 전환을 제공한다. */
  const field = (name, label, placeholder, autoComplete, hint) => {
    const password = name === 'password' || name === 'passwordConfirm'
    const message = fieldErrors[name] || hint
    return (
      <div className="auth-field">
        <label htmlFor={name}>{label}</label>
        <div className="auth-input">
          <input id={name} name={name} value={form[name]} onChange={change(name)}
            type={password && !visible ? 'password' : 'text'} autoComplete={autoComplete}
            autoCapitalize="none" placeholder={placeholder} required
            aria-invalid={Boolean(fieldErrors[name])} aria-describedby={message ? name + '-hint' : undefined} />
          {name === 'password' && <button type="button" className="auth-icon"
            aria-label={visible ? '비밀번호 숨기기' : '비밀번호 표시'} aria-pressed={visible}
            onClick={() => setVisible(!visible)}>
            {visible ? <VisibilityOffOutlined /> : <VisibilityOutlined />}
          </button>}
        </div>
        {message && <small id={name + '-hint'} className={fieldErrors[name] ? 'auth-error' : ''}>{message}</small>}
      </div>
    )
  }

  return (
    <div className="auth-page auth-page--modal">
      <section className="auth-panel" aria-labelledby="auth-title">
        <header className={isSignup ? 'auth-hero auth-hero--signup' : 'auth-hero'}>
          <div className="auth-bar">
            {isSignup && <button type="button" className="auth-icon auth-back" aria-label="로그인으로 돌아가기"
              disabled={submitting} onClick={() => switchMode('login')}><ArrowBackRounded /></button>}
            <Logo label="로그인" color="inherit" accent="#bce9cb" />
            <span className="auth-brand-mark"><ExploreRounded aria-hidden="true" /></span>
            {onClose && <button type="button" className="auth-icon auth-close" aria-label="로그인 닫기"
              disabled={submitting} onClick={onClose}><CloseRounded /></button>}
          </div>
          <div className="auth-intro">
            <h1 ref={title} tabIndex={-1} id="auth-title">{isSignup ? '계정 만들기' : '로그인'}</h1>
            <p>{isSignup ? '오디세이에서 사용할 정보를 입력해 주세요.' : '내 항구를 찾는 그날까지.'}</p>
          </div>
        </header>
        <form className="auth-form" onSubmit={submit}>
          {error && <Alert severity="error">{error}</Alert>}
          {kakaoEnabled && <>
            <button type="button" className="auth-kakao" onClick={startKakaoLogin} disabled={submitting}>
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 3C6.48 3 2 6.48 2 10.77c0 2.77 1.86 5.2 4.66 6.57l-.95 3.48c-.08.3.26.54.52.37l4.1-2.72c.55.07 1.1.11 1.67.11 5.52 0 10-3.48 10-7.81S17.52 3 12 3z" /></svg>
              카카오로 시작하기
            </button>
            <div className="auth-divider" role="separator"><span>또는 {isSignup ? '아이디로 가입' : '아이디로 로그인'}</span></div>
          </>}
          {field('loginId', '아이디', isSignup ? '영문 소문자·숫자·밑줄 4~30자' : '아이디 입력', 'username')}
          {isSignup && field('nickname', '닉네임', '사용할 닉네임 입력', 'nickname')}
          {field('password', '비밀번호', isSignup ? '8자 이상 입력' : '비밀번호 입력', isSignup ? 'new-password' : 'current-password')}
          {isSignup && field('passwordConfirm', '비밀번호 확인', '비밀번호 다시 입력', 'new-password')}
          <footer className="auth-actions">
            <button className="auth-submit" disabled={submitting} type="submit">
              {submitting ? '처리 중…' : isSignup ? '가입하고 시작하기' : '로그인'}<ArrowForwardRounded />
            </button>
            {!isSignup && <div className="auth-secondary">처음 오셨나요?
              <button type="button" onClick={() => switchMode('signup')} disabled={submitting}>회원가입</button>
            </div>}
          </footer>
        </form>
      </section>
    </div>
  )
}
