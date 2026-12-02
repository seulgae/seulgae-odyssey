import { useEffect, useRef, useState } from 'react'
import { flushSync } from 'react-dom'
import AddRounded from '@mui/icons-material/AddRounded'
import ExpandMoreRounded from '@mui/icons-material/ExpandMoreRounded'
import PlayArrowRounded from '@mui/icons-material/PlayArrowRounded'
import RemoveRounded from '@mui/icons-material/RemoveRounded'
import TimerOutlined from '@mui/icons-material/TimerOutlined'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Dialog from '@mui/material/Dialog'
import IconButton from '@mui/material/IconButton'
import InputAdornment from '@mui/material/InputAdornment'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import PageHeader from '../components/common/PageHeader.jsx'
import './pomodoro.css'

const TIME_FIELDS = [
  { key: 'hours', label: '시간', max: 99 },
  { key: 'minutes', label: '분', max: 59 },
  { key: 'seconds', label: '초', max: 59 },
]
const TIME_PRESETS = [15, 25, 50]
const MAX_ROUNDS = 99
const MAX_REST_MINUTES = 99
const INITIAL_VALUES = { hours: '0', minutes: '25', seconds: '0', restMinutes: '5', rounds: '1' }

/**
 * 현재 탭을 제어하는 워커와 관계없이 타이머 알림 워커의 활성화를 기다린다.
 * @param {ServiceWorkerRegistration} registration 타이머 워커 등록
 * @returns {Promise<void>} 등록이 활성화되거나 실패할 때까지 대기
 */
function waitForNotificationWorker(registration) {
  if (registration.active) return Promise.resolve()
  const worker = registration.installing ?? registration.waiting
  if (!worker) return Promise.reject(new Error('타이머 알림 워커를 찾을 수 없어요.'))

  return new Promise((resolve, reject) => {
    const finish = (error) => {
      window.clearTimeout(timeout)
      worker.removeEventListener('statechange', checkState)
      if (error) reject(error)
      else resolve()
    }
    const checkState = () => {
      if (worker.state === 'activated') finish()
      else if (worker.state === 'redundant') finish(new Error('타이머 알림 워커가 활성화되지 않았어요.'))
    }
    const timeout = window.setTimeout(() => finish(new Error('타이머 알림 워커 활성화 시간이 초과됐어요.')), 5000)
    worker.addEventListener('statechange', checkState)
    checkState()
  })
}

/** 마지막 회차 완료를 기기 알림과 세 번의 짧은 진동으로 알린다. */
async function notifyCompletion() {
  const pattern = [180, 120, 180, 120, 180]
  const vibrated = navigator.vibrate?.(pattern)
  if (window.Notification?.permission !== 'granted') return

  const title = '뽀모도로 완료'
  const options = {
    body: '설정한 집중·휴식 회차를 모두 마쳤어요.',
    icon: '/icons/icon.svg',
    tag: 'pomodoro-complete',
    renotify: true,
    vibrate: vibrated ? [] : pattern,
  }
  try {
    if (navigator.serviceWorker) {
      const registration = await navigator.serviceWorker.register('/pomodoro-notifications.js', { scope: '/pomodoro' })
      await waitForNotificationWorker(registration)
      await registration.showNotification(title, options)
      return
    }
  } catch {
    // 서비스 워커 알림을 열지 못하면 브라우저의 일반 알림을 시도한다.
  }
  new Notification(title, options)
}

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
 * 마감 시각을 기준으로 집중과 휴식을 번갈아 진행하는 타이머.
 * @author seulgae
 * @version 1.0, 워커 등록 범위와 무관하게 완료 알림을 전달하고 알림 소리를 허용
 * @see AppRoutes
 */
export default function PomodoroPage() {
  const [values, setValues] = useState(INITIAL_VALUES)
  const [customTimeOpen, setCustomTimeOpen] = useState(false)
  const [error, setError] = useState('')
  const [session, setSession] = useState(null)
  const [clock, setClock] = useState(Date.now)
  const screenRef = useRef(null)
  const completionNotified = useRef(false)

  const focusSeconds = Number(values.hours) * 3600 + Number(values.minutes) * 60 + Number(values.seconds)
  const validTime = TIME_FIELDS.every(({ key, max }) => /^\d+$/.test(values[key]) && Number(values[key]) <= max)
  const restMinutes = Number(values.restMinutes)
  const rounds = Number(values.rounds)
  const cycleDuration = session ? session.focusDuration + session.restDuration : 0
  const totalDuration = session ? cycleDuration * session.rounds : 0
  const remaining = session ? Math.min(totalDuration, Math.max(0, session.pausedRemaining ?? session.deadline - clock)) : 0
  const complete = Boolean(session && remaining === 0)
  const paused = session?.pausedRemaining != null
  const running = Boolean(session && !paused && !complete)
  // 회차 하나에 집중과 휴식을 모두 포함해 백그라운드에서도 절대 시간으로 현재 단계를 찾는다.
  const elapsed = totalDuration - remaining
  const cycleElapsed = cycleDuration ? elapsed % cycleDuration : 0
  const round = session ? Math.min(session.rounds, Math.floor(elapsed / cycleDuration) + 1) : 0
  const resting = Boolean(session && !complete && cycleElapsed >= session.focusDuration)
  const phaseDuration = resting ? session.restDuration : session?.focusDuration
  const phaseRemaining = !session || complete ? 0 : (resting ? cycleDuration : phaseDuration) - cycleElapsed
  const progress = session ? 100 * (1 - phaseRemaining / phaseDuration) : 0

  useEffect(() => {
    if (!complete || completionNotified.current) return
    completionNotified.current = true
    void notifyCompletion().catch(() => {})
  }, [complete])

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
   * 설정값을 갱신하고 이전 입력 오류를 지운다.
   * @param {string} key 변경할 입력의 이름
   * @param {string} value 새 입력값
   */
  const changeValue = (key, value) => {
    setValues((current) => ({ ...current, [key]: value }))
    setError('')
  }

  /**
   * 빠른 선택의 시간으로 집중 시간을 설정한다.
   * @param {number} minutes 한 회차의 집중 시간(분)
   */
  const selectPreset = (minutes) => {
    setValues((current) => ({ ...current, hours: '0', minutes: String(minutes), seconds: '0' }))
    setCustomTimeOpen(false)
    setError('')
  }

  /**
   * 양식을 검증하고 가로 집중 화면에서 타이머를 시작한다.
   * @param {React.FormEvent<HTMLFormElement>} event 설정 양식 제출 이벤트
   */
  const start = (event) => {
    event.preventDefault()
    if (!validTime || !focusSeconds) {
      setCustomTimeOpen(true)
      setError(validTime
        ? '집중 시간을 1초 이상으로 설정해 주세요.'
        : '시간은 0~99, 분과 초는 0~59 사이의 정수로 입력해 주세요.')
      return
    }
    if (!/^\d+$/.test(values.rounds) || rounds < 1 || rounds > MAX_ROUNDS) {
      setError('반복 횟수는 1~99 사이로 입력해 주세요.')
      return
    }
    if (!/^\d+$/.test(values.restMinutes) || restMinutes > MAX_REST_MINUTES) {
      setError('휴식 시간은 0~99분 사이의 정수로 입력해 주세요.')
      return
    }

    const focusDuration = focusSeconds * 1000
    const restDuration = restMinutes * 60_000
    const now = Date.now()
    completionNotified.current = false
    if (window.Notification?.permission === 'default') {
      void Notification.requestPermission().catch(() => {})
    }
    // 전체화면 요청은 시작 버튼의 사용자 입력 안에서 실행해야 한다.
    flushSync(() => {
      setError('')
      setClock(now)
      setSession({ focusDuration, restDuration, rounds,
        deadline: now + (focusDuration + restDuration) * rounds, pausedRemaining: null })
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

  /** 집중·휴식 중 남은 전체 시간을 보존해 일시정지하거나 다시 시작한다. */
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
      <PageHeader title="뽀모도로 타이머" />
      <Card component="form" noValidate onSubmit={start} className="pomodoro-setup">
        <div className="pomodoro-preview">
          <div className="pomodoro-preview-label"><TimerOutlined fontSize="small" /> 한 번에 집중할 시간</div>
          <output aria-label="설정한 집중 시간" className="pomodoro-preview-clock">
            {validTime ? formatClock(focusSeconds) : '––:––:––'}
          </output>
        </div>

        <div className="pomodoro-settings">
          <div>
            <div className="pomodoro-settings-heading">
              <Typography sx={{ fontWeight: 700 }} component="h2" variant="subtitle1">집중 시간</Typography>
              <Button type="button" size="small" endIcon={<ExpandMoreRounded className="pomodoro-expand-icon" />}
                aria-expanded={customTimeOpen} aria-controls="pomodoro-custom-time"
                onClick={() => setCustomTimeOpen((open) => !open)}>
                직접 설정
              </Button>
            </div>
            <div className="pomodoro-presets" role="group" aria-label="빠른 시간 선택">
              {TIME_PRESETS.map((minutes) => {
                const selected = validTime && focusSeconds === minutes * 60
                return (
                  <Button key={minutes} type="button" variant={selected ? 'contained' : 'outlined'} disableElevation
                    aria-pressed={selected} onClick={() => selectPreset(minutes)}>
                    {minutes}분
                  </Button>
                )
              })}
            </div>
            <div id="pomodoro-custom-time" className="pomodoro-time-inputs" hidden={!customTimeOpen}>
              {TIME_FIELDS.map(({ key, label, max }) => (
                <TextField key={key} name={key} type="number" size="small" label={label} value={values[key]}
                  onChange={(event) => changeValue(key, event.target.value)}
                  slotProps={{ htmlInput: { min: 0, max, step: 1, inputMode: 'numeric' } }}
                />
              ))}
            </div>
          </div>

          <div className="pomodoro-setting-row">
            <div>
              <Typography sx={{ fontWeight: 700 }} component="label" htmlFor="pomodoro-rest-minutes" variant="subtitle1">
                휴식 시간
              </Typography>
              <Typography id="pomodoro-rest-hint" variant="body2" color="text.secondary">
                집중이 끝날 때마다 시작돼요. 0분이면 건너뛰어요.
              </Typography>
            </div>
            <TextField
              id="pomodoro-rest-minutes" name="restMinutes" type="number" value={values.restMinutes}
              onChange={(event) => changeValue('restMinutes', event.target.value)}
              sx={{ width: '7rem', flexShrink: 0 }}
              slotProps={{
                htmlInput: { min: 0, max: MAX_REST_MINUTES, step: 1, inputMode: 'numeric', 'aria-describedby': 'pomodoro-rest-hint' },
                input: { endAdornment: <InputAdornment position="end">분</InputAdornment> },
              }}
            />
          </div>
          <div className="pomodoro-setting-row">
            <Typography sx={{ fontWeight: 700 }} component="label" htmlFor="pomodoro-rounds" variant="subtitle1">반복 횟수</Typography>
            <div className="pomodoro-stepper">
              <IconButton type="button" aria-label="반복 횟수 줄이기" disabled={rounds <= 1}
                onClick={() => changeValue('rounds', String(Math.min(MAX_ROUNDS, Math.floor(rounds) - 1)))}>
                <RemoveRounded fontSize="small" />
              </IconButton>
              <input id="pomodoro-rounds" name="rounds" type="number" min="1" max={MAX_ROUNDS} step="1"
                inputMode="numeric" value={values.rounds} onChange={(event) => changeValue('rounds', event.target.value)} />
              <IconButton type="button" aria-label="반복 횟수 늘리기" disabled={rounds >= MAX_ROUNDS}
                onClick={() => changeValue('rounds', String(Math.max(1, Math.floor(rounds) + 1)))}>
                <AddRounded fontSize="small" />
              </IconButton>
            </div>
          </div>
          {error && <Alert severity="error">{error}</Alert>}
          <Button type="submit" variant="contained" size="large" startIcon={<PlayArrowRounded />} fullWidth disableElevation>
            집중 시작
          </Button>
        </div>
      </Card>

      <Dialog
        open={Boolean(session)}
        fullScreen
        aria-labelledby="pomodoro-focus-title"
        slotProps={{ paper: { sx: { overflow: 'hidden', bgcolor: '#0c2527' } } }}
      >
        {session && (
          <div className="pomodoro-screen" ref={screenRef}>
            <div className="pomodoro-focus" data-phase={resting ? 'rest' : 'focus'}>
              <Typography id="pomodoro-focus-title" component="h2" className="pomodoro-title">
                뽀모도로 타이머
              </Typography>
              <Box role="status" className="pomodoro-round">
                {complete ? `타이머 완료 · ${session.rounds}회`
                  : `${resting ? '휴식 중' : '집중 중'} · ${round} / ${session.rounds}회차${paused ? ' · 일시정지' : ''}`}
              </Box>
              <Box component="output" role="timer" aria-label={resting ? '남은 휴식 시간' : '남은 집중 시간'}
                aria-live="off" className="pomodoro-clock">
                {formatClock(Math.ceil(phaseRemaining / 1000))}
              </Box>
              <div className="pomodoro-progress" role="progressbar" aria-label="현재 단계 진행률" aria-valuenow={Math.floor(progress)}>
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
