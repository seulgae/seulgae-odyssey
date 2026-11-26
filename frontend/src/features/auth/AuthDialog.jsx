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
import Logo from '../../components/common/Logo.jsx'

const EMPTY = { loginId: '', password: '', passwordConfirm: '', nickname: '' }

/**
 * 첫 화면의 로그인 / 회원가입 팝업. 로그인 전에는 닫을 수 없다.
 */
export default function AuthDialog() {
  const { login, signup } = useAuth()
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState(EMPTY)
  const [error, setError] = useState(null)
  const [fieldErrors, setFieldErrors] = useState({})
  const [submitting, setSubmitting] = useState(false)

  const isSignup = mode === 'signup'

  const change = (field) => (event) => setForm((prev) => ({ ...prev, [field]: event.target.value }))

  const switchMode = (_, next) => {
    setMode(next)
    setError(null)
    setFieldErrors({})
  }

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
    <Dialog open maxWidth="xs" fullWidth slotProps={{ backdrop: { sx: { backdropFilter: 'blur(4px)', bgcolor: 'rgba(25, 31, 40, 0.18)' } } }}>
      <DialogContent sx={{ p: { xs: 3, sm: 4 } }}>
        <Stack spacing={0.5} sx={{ alignItems: 'center', mb: 2 }}>
          <Logo size={24} />
          <Typography variant="body2" color="text.secondary">
            Until I find my harbor.
          </Typography>
        </Stack>

        <Tabs value={mode} onChange={switchMode} variant="fullWidth" sx={{ mb: 3 }}>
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
          <Button type="submit" variant="contained" size="large" disabled={submitting}>
            {isSignup ? '가입하고 시작하기' : '로그인'}
          </Button>
        </Stack>
      </DialogContent>
    </Dialog>
  )
}
