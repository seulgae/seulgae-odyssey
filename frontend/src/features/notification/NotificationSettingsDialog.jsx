import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import FormControlLabel from '@mui/material/FormControlLabel'
import Stack from '@mui/material/Stack'
import Switch from '@mui/material/Switch'
import TextField from '@mui/material/TextField'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import {
  fetchNotificationSettings,
  saveNotificationSettings,
  sendTestNotification,
} from '../../api/odyssey.js'

/**
 * 알림 설정 팝업
 * - 아침 요약 받기 / 요약 시각 (서버 저장). 알림은 상단 벨 목록에 쌓인다.
 * - 테스트 알림 보내기
 * @author seulgae
 * @version 1.1, 모바일 푸시 제거 (벨 알림만)
 */
export default function NotificationSettingsDialog({ onClose }) {
  const theme = useTheme()
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'))
  const [settings, setSettings] = useState(null)
  const [message, setMessage] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    fetchNotificationSettings().then(setSettings, setError)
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

  const test = () =>
    run(async () => {
      await sendTestNotification()
      setMessage('테스트 알림을 만들었어요. 상단 벨에서 확인해 보세요.')
    })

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

          <Stack direction="row">
            <Button onClick={test} disabled={busy}>
              테스트 알림 보내기
            </Button>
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
