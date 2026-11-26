import { useState } from 'react'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogContent from '@mui/material/DialogContent'
import Stack from '@mui/material/Stack'
import Tab from '@mui/material/Tab'
import Tabs from '@mui/material/Tabs'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { useAuth } from '../../auth/authContext.js'
import ArrowForwardRounded from '@mui/icons-material/ArrowForwardRounded'
import './auth-dialog.css'

const EMPTY = { loginId: '', password: '', passwordConfirm: '', nickname: '' }

/**
 * 항구 풍경과 함께 로그인 및 회원가입 양식을 제공한다.
 * @author seulgae
 * @version 1.0, 반응형 인증 화면 개편
 * @see "LandingPage"
 * @returns {React.JSX.Element} 인증 대화상자
 */
export default function AuthDialog() {
  const { login, signup } = useAuth()
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState(EMPTY)
  const [error, setError] = useState(null)
  const [fieldErrors, setFieldErrors] = useState({})
  const [submitting, setSubmitting] = useState(false)

  const isSignup = mode === 'signup'

  /** 지정한 필드의 입력값을 갱신할 이벤트 핸들러를 반환한다. */
  const change = (field) => (event) => setForm((prev) => ({ ...prev, [field]: event.target.value }))

  /** 인증 방식을 변경하고 이전 양식의 오류를 지운다. */
  const switchMode = (_, next) => {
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

  return (
    <Dialog open fullWidth maxWidth={false} aria-labelledby="auth-title"
      slotProps={{ paper: { className: 'harbor-card' }, backdrop: { sx: { bgcolor: '#e8efeb' } } }}>
      <DialogContent className="harbor-layout" sx={{ p: 0 }}>
        <header className="harbor-cover">
          <span className="harbor-brand">odyssey<span>(home);</span></span>
          <p>내 항구를 찾는<br />그날까지.</p>
          <div className="harbor-scene" aria-hidden="true">
            <i className="harbor-sun" /><i className="harbor-water" />
            <i className="harbor-island" /><i className="harbor-tower" />
          </div>
        </header>
        <section className="harbor-form">
          <Typography id="auth-title" component="h1" sx={{ fontSize: 28, fontWeight: 800, letterSpacing: '-0.06em', mb: 2 }}>
            {isSignup ? '회원가입' : '로그인'}
          </Typography>
          <Tabs aria-label="인증 방식" value={mode} onChange={switchMode} variant="fullWidth" className="harbor-tabs">
            <Tab value="login" label="로그인" />
            <Tab value="signup" label="회원가입" />
          </Tabs>

          <Stack component="form" spacing={2} onSubmit={submit} noValidate>
            {error && <Alert severity="error">{error}</Alert>}
            <TextField
              label="아이디"
              value={form.loginId}
              onChange={change('loginId')}
              autoComplete="username"
              autoCapitalize="none"
              autoFocus
              error={Boolean(fieldErrors.loginId)}
              helperText={fieldErrors.loginId ?? (isSignup ? '영문 소문자·숫자·밑줄 4~30자' : undefined)}
            />
            {isSignup && (
              <TextField
                label="닉네임"
                value={form.nickname}
                onChange={change('nickname')}
                error={Boolean(fieldErrors.nickname)}
                helperText={fieldErrors.nickname}
              />
            )}
            <TextField
              label="비밀번호"
              type="password"
              value={form.password}
              onChange={change('password')}
              autoComplete={isSignup ? 'new-password' : 'current-password'}
              error={Boolean(fieldErrors.password)}
              helperText={fieldErrors.password ?? (isSignup ? '8자 이상' : undefined)}
            />
            {isSignup && (
              <TextField
                label="비밀번호 확인"
                type="password"
                value={form.passwordConfirm}
                onChange={change('passwordConfirm')}
                autoComplete="new-password"
                error={Boolean(fieldErrors.passwordConfirm)}
                helperText={fieldErrors.passwordConfirm}
              />
            )}
            <Button type="submit" variant="contained" size="large" endIcon={<ArrowForwardRounded />} disabled={submitting}>
              {isSignup ? '가입하고 시작하기' : '로그인'}
            </Button>
          </Stack>
        </section>
      </DialogContent>
    </Dialog>
  )
}
