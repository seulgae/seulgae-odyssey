import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Divider from '@mui/material/Divider'
import FormControlLabel from '@mui/material/FormControlLabel'
import Stack from '@mui/material/Stack'
import Switch from '@mui/material/Switch'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import {
  fetchNotificationSettings,
  fetchPushConfig,
  saveNotificationSettings,
  sendTestNotification,
} from '../../api/odyssey.js'
import {
  disablePushOnThisDevice,
  enablePushOnThisDevice,
  permissionState,
  pushSupported,
  storedToken,
} from './pushClient.js'

const PERMISSION_LABEL = {
  granted: { label: '허용됨', color: 'success' },
  denied: { label: '거부됨', color: 'error' },
  default: { label: '아직 묻지 않음', color: 'default' },
  unsupported: { label: '지원 안 함', color: 'default' },
}

/**
 * 알림 설정 팝업
 * - 모바일 푸시 받기 / 아침 요약 받기 / 요약 시각 (서버 저장)
 * - 이 기기: 알림 권한 상태, 등록 여부, 등록·해제 (권한 요청은 버튼으로만)
 * - 테스트 알림 보내기
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 */
export default function NotificationSettingsDialog({ onClose }) {
  const theme = useTheme()
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'))
  const [settings, setSettings] = useState(null)
  const [server, setServer] = useState(null)
  const [supported, setSupported] = useState(null)
  const [permission, setPermission] = useState(permissionState())
  const [registered, setRegistered] = useState(Boolean(storedToken()))
  const [message, setMessage] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    fetchNotificationSettings().then(setSettings, setError)
    fetchPushConfig().then(setServer, () => setServer(null))
    pushSupported().then(setSupported)
  }, [])

  const run = async (action) => {
    setBusy(true)
    setError(null)
    setMessage(null)
    try {
      await action()
    } catch (e) {
      setError(e)
    } finally {
      setBusy(false)
    }
  }

  const save = (next) =>
    run(async () => {
      setSettings(await saveNotificationSettings(next))
    })

  const enable = () =>
    run(async () => {
      const result = await enablePushOnThisDevice()
      setPermission(permissionState())
      if (result === 'registered') {
        setRegistered(true)
        setMessage('이 기기에서 알림을 받을 수 있어요.')
      } else if (result === 'denied') {
        setMessage('알림 권한이 거부됐어요. 브라우저(또는 앱) 설정의 알림에서 직접 허용해 주세요.')
      } else {
        setMessage('이 브라우저는 웹 푸시를 지원하지 않아요.')
      }
    })

  const disable = () =>
    run(async () => {
      await disablePushOnThisDevice()
      setRegistered(false)
      setMessage('이 기기의 알림을 해제했어요.')
    })

  const test = () =>
    run(async () => {
      await sendTestNotification()
      setMessage('테스트 알림을 만들었어요. 푸시가 켜져 있으면 잠시 뒤 이 기기에 도착해요.')
    })

  const permissionChip = PERMISSION_LABEL[supported === false ? 'unsupported' : permission] ?? PERMISSION_LABEL.default

  return (
    <Dialog open onClose={busy ? undefined : onClose} fullScreen={fullScreen} fullWidth maxWidth="xs">
      <DialogTitle>알림 설정</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2}>
          {error && <Alert severity="error">{error.message}</Alert>}
          {message && <Alert severity="info">{message}</Alert>}

          {settings && (
            <Stack spacing={1}>
              <FormControlLabel
                control={
                  <Switch checked={settings.pushEnabled} disabled={busy} onChange={(e) => save({ ...settings, pushEnabled: e.target.checked })} />
                }
                label="모바일 푸시 알림 받기"
              />
              <FormControlLabel
                control={
                  <Switch
                    checked={settings.dailySummaryEnabled}
                    disabled={busy}
                    onChange={(e) => save({ ...settings, dailySummaryEnabled: e.target.checked })}
                  />
                }
                label="매일 아침 요약 받기"
              />
              <TextField
                type="time"
                size="small"
                label="아침 요약 시각"
                value={settings.dailySummaryTime}
                disabled={busy || !settings.dailySummaryEnabled}
                onChange={(e) => e.target.value && save({ ...settings, dailySummaryTime: e.target.value })}
                slotProps={{ inputLabel: { shrink: true }, htmlInput: { step: 600, max: '21:59' } }}
                helperText="00:00~21:59 사이. 오늘 마감 할 일·기한 지난 할 일·마감 임박 지원을 한 번에 알려 줘요. 알릴 것이 없는 날은 보내지 않아요."
              />
            </Stack>
          )}

          <Divider />

          <Stack spacing={1}>
            <Typography variant="subtitle2">이 기기</Typography>
            <Stack direction="row" spacing={1} sx={{ alignItems: 'center', flexWrap: 'wrap', rowGap: 1 }}>
              <Typography variant="body2" color="text.secondary">
                알림 권한
              </Typography>
              <Chip size="small" label={permissionChip.label} color={permissionChip.color} />
              <Typography variant="body2" color="text.secondary" sx={{ ml: 1 }}>
                등록
              </Typography>
              <Chip size="small" label={registered ? '등록됨' : '안 됨'} color={registered ? 'primary' : 'default'} />
            </Stack>
            {server && !server.web && (
              <Alert severity="warning">서버에 Firebase 웹 설정이 없어 이 기기를 등록할 수 없어요.</Alert>
            )}
            {server && server.fcmAvailable && !server.kafkaEnabled && (
              <Alert severity="warning">서버의 푸시 발송(Kafka)이 아직 켜지지 않아 푸시가 가지 않아요. (벨 알림은 정상)</Alert>
            )}
            {server && !server.fcmAvailable && (
              <Alert severity="warning">서버에 Firebase 설정이 아직 없어 푸시가 발송되지 않아요. (벨 알림은 정상)</Alert>
            )}
            {permission === 'denied' && (
              <Alert severity="info">알림 권한이 거부돼 있어요. 다시 묻지 않으니, 휴대폰의 앱(브라우저) 알림 설정에서 허용해 주세요.</Alert>
            )}
            <Stack direction="row" spacing={1}>
              {registered ? (
                <Button variant="outlined" onClick={disable} disabled={busy}>
                  이 기기 해제
                </Button>
              ) : (
                <Button variant="contained" onClick={enable} disabled={busy || !server?.web || supported === false || permission === 'denied'}>
                  이 기기에서 알림 받기
                </Button>
              )}
              <Button onClick={test} disabled={busy}>
                테스트 알림 보내기
              </Button>
            </Stack>
            <Typography variant="caption" color="text.secondary">
              안드로이드는 홈 화면에 설치한 앱이나 크롬에서 받을 수 있어요. 배터리 최적화·방해 금지 설정에 따라 늦거나 안 보일 수 있어요.
            </Typography>
          </Stack>
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} disabled={busy}>
          닫기
        </Button>
      </DialogActions>
    </Dialog>
  )
}
