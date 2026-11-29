import { useEffect, useRef, useState } from 'react'
import { flushSync } from 'react-dom'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Dialog from '@mui/material/Dialog'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import PageHeader from '../components/common/PageHeader.jsx'
import './pomodoro.css'

const FIELDS = [
  { key: 'hours', label: '시', min: 0, max: 99 },
  { key: 'minutes', label: '분', min: 0, max: 59 },
  { key: 'seconds', label: '초', min: 0, max: 59 },
  { key: 'rounds', label: '횟수', min: 1, max: 99 },
]
const INITIAL_VALUES = { hours: '0', minutes: '25', seconds: '0', rounds: '1' }

/**
 * 남은 초를 시:분:초 형식으로 변환한다.
 * @param {number} seconds 남은 초
 * @returns {string} 두 자릿수 단위로 표시할 시간
 */
function formatClock(seconds) {
  return [Math.floor(seconds / 3600), Math.floor(seconds / 60) % 60, seconds % 60]
    .map((value) => String(value).padStart(2, '0')).join(':')
}

/**
 * 마감 시각을 기준으로 남은 회차를 계산하는 집중 타이머.
 * @author seulgae
 * @version 1.0, 시·분·초와 횟수 설정 및 가로 집중 화면 추가
 * @see AppRoutes
 */
export default function PomodoroPage() {
  const [values, setValues] = useState(INITIAL_VALUES)
  const [error, setError] = useState('')
  const [session, setSession] = useState(null)
  const [clock, setClock] = useState(Date.now)
  const screenRef = useRef(null)

  const remaining = session ? Math.max(0, session.pausedRemaining ?? session.deadline - clock) : 0
  const complete = Boolean(session && remaining === 0)
  const paused = session?.pausedRemaining != null
  const running = Boolean(session && !paused && !complete)
  const roundsLeft = session ? Math.ceil(remaining / session.duration) : 0
  const round = session ? Math.min(session.rounds, session.rounds - roundsLeft + 1) : 0
  const roundRemaining = roundsLeft ? remaining - (roundsLeft - 1) * session.duration : 0
  const progress = session ? 100 * (1 - roundRemaining / session.duration) : 0

  useEffect(() => {
    if (!running) return undefined

    // 백그라운드에서 타이머 호출이 지연되어도 마감 시각을 기준으로 현재 시간을 다시 계산한다.
    const tick = () => setClock(Date.now())
    const interval = window.setInterval(tick, 150)
    let cancelled = false
    let requesting = false
    let wakeLock

    /** 집중 화면이 보이면 브라우저가 지원하는 동안 화면이 꺼지지 않도록 요청한다. */
    const preventSleep = async () => {
      if (document.hidden || requesting || !navigator.wakeLock || (wakeLock && !wakeLock.released)) return
      requesting = true
      try {
        const lock = await navigator.wakeLock.request('screen')
        if (cancelled || document.hidden) await lock.release()
        else wakeLock = lock
      } catch {
        // 화면 깨우기 권한이 없어도 카운트다운은 계속 진행한다.
      } finally {
        requesting = false
      }
    }

    /** 화면에 돌아오면 경과 시간과 화면 깨우기 상태를 다시 확인한다. */
    const onVisibilityChange = () => {
      tick()
      void preventSleep()
    }
    document.addEventListener('visibilitychange', onVisibilityChange)
    void preventSleep()
    return () => {
      cancelled = true
      window.clearInterval(interval)
      document.removeEventListener('visibilitychange', onVisibilityChange)
      if (wakeLock && !wakeLock.released) void wakeLock.release().catch(() => {})
    }
  }, [running])

  /**
   * 양식을 검증하고 가로 집중 화면에서 타이머를 시작한다.
   * @param {React.FormEvent<HTMLFormElement>} event 설정 양식 제출 이벤트
   */
  const start = (event) => {
    event.preventDefault()
    const duration = (Number(values.hours) * 3600 + Number(values.minutes) * 60 + Number(values.seconds)) * 1000
    if (!duration) {
      setError('집중 시간을 1초 이상으로 설정해 주세요.')
      return
    }

    const rounds = Number(values.rounds)
    const now = Date.now()
    // 전체화면 요청은 시작 버튼의 사용자 입력 안에서 실행해야 한다.
    flushSync(() => {
      setError('')
      setClock(now)
      setSession({ duration, rounds, deadline: now + duration * rounds, pausedRemaining: null })
    })
    const screen = screenRef.current
    if (!screen?.requestFullscreen || document.fullscreenElement) return
    void screen.requestFullscreen().then(() => {
      if (document.fullscreenElement === screen && window.matchMedia('(pointer: coarse)').matches) {
        return window.screen.orientation?.lock?.('landscape')
      }
    }).catch(() => {
      // 브라우저가 전체화면이나 화면 회전을 제한하면 집중 화면의 가로 레이아웃을 사용한다.
    })
  }

  /** 현재 마감 시각을 보존해 일시정지하거나, 남은 시간만큼 마감 시각을 다시 잡는다. */
  const togglePause = () => {
    const now = Date.now()
    setClock(now)
    setSession((current) => {
      if (current.pausedRemaining != null) {
        return { ...current, deadline: now + current.pausedRemaining, pausedRemaining: null }
      }
      return { ...current, pausedRemaining: Math.max(0, current.deadline - now) }
    })
  }

  /** 집중 화면을 닫고 같은 입력값이 있는 설정 화면으로 돌아간다. */
  const stop = () => {
    if (screenRef.current && document.fullscreenElement === screenRef.current) {
      void document.exitFullscreen().catch(() => {})
    }
    setSession(null)
  }

  return (
    <>
      <PageHeader title="뽀모도로 타이머" description="집중 시간과 반복 횟수를 설정하세요." />
      <Card component="form" onSubmit={start} sx={{ maxWidth: 600, p: { xs: 2, sm: 3 } }}>
        <Stack spacing={2.5}>
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: 'repeat(2, 1fr)', sm: 'repeat(4, 1fr)' }, gap: 1.5 }}>
            {FIELDS.map(({ key, label, min, max }) => (
              <TextField key={key} name={key} type="number" label={label} required value={values[key]}
                onChange={(event) => {
                  setValues((current) => ({ ...current, [key]: event.target.value }))
                  setError('')
                }}
                slotProps={{ htmlInput: { min, max, step: 1, inputMode: 'numeric' } }}
              />
            ))}
          </Box>
          {error && <Alert severity="error">{error}</Alert>}
          <Button type="submit" variant="contained" size="large" sx={{ alignSelf: { xs: 'stretch', sm: 'flex-end' } }}>
            확인 · 집중 시작
          </Button>
        </Stack>
      </Card>

      <Dialog
        open={Boolean(session)}
        fullScreen
        aria-labelledby="pomodoro-focus-title"
        disableEscapeKeyDown
        slotProps={{ paper: { sx: { overflow: 'hidden', bgcolor: '#0c2527' } } }}
      >
        {session && (
          <div className="pomodoro-screen" ref={screenRef}>
            <div className="pomodoro-focus">
              <Typography id="pomodoro-focus-title" component="h2" className="pomodoro-title">
                뽀모도로 타이머
              </Typography>
              <Box role="status" className="pomodoro-round">
                {complete ? `집중 완료 · ${session.rounds}회` : `${round} / ${session.rounds}회차${paused ? ' · 일시정지' : ''}`}
              </Box>
              <Box component="output" role="timer" aria-label="남은 집중 시간" aria-live="off" className="pomodoro-clock">
                {formatClock(Math.ceil(roundRemaining / 1000))}
              </Box>
              <div className="pomodoro-progress" role="progressbar" aria-label="현재 회차 진행률" aria-valuenow={Math.floor(progress)}>
                <div style={{ width: `${progress}%` }} />
              </div>
              <Stack direction="row" spacing={1.5} sx={{ mt: 'clamp(10px, 5cqh, 32px)' }}>
                {!complete && (
                  <Button variant="contained" onClick={togglePause}
                    sx={{ bgcolor: '#bcebe0', color: '#103634', '&:hover': { bgcolor: '#e3fbf5' } }}>
                    {paused ? '계속' : '일시정지'}
                  </Button>
                )}
                <Button variant="outlined" onClick={stop} sx={{ color: 'inherit', borderColor: '#a2c8c0' }}>
                  {complete ? '설정으로 돌아가기' : '종료'}
                </Button>
              </Stack>
            </div>
          </div>
        )}
      </Dialog>
    </>
  )
}
