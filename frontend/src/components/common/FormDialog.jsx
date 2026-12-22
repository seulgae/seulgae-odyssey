import { useState } from 'react'
import CloseRounded from '@mui/icons-material/CloseRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import IconButton from '@mui/material/IconButton'
import Stack from '@mui/material/Stack'
import Tab from '@mui/material/Tab'
import Tabs from '@mui/material/Tabs'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import AiImportPanel from '../../features/import/AiImportPanel.jsx'

/**
 * 등록·수정 공용 팝업. 모바일에서는 전체 화면으로 연다.
 * 부모는 열 때만 이 컴포넌트를 렌더링한다. (닫으면 입력 상태가 자연스럽게 초기화됨)
 * onSubmit / onDelete 가 예외를 던지면 메시지를 팝업 안에 표시한다.
 * aiTarget 을 주면(새로 추가할 때) "직접 입력 | AI로 입력" 탭을 보여준다.
 */
export default function FormDialog({
  title,
  onClose,
  onSubmit,
  onDelete,
  deleteMessage,
  submitLabel = '저장',
  submitDisabled = false,
  aiTarget,
  children,
}) {
  const theme = useTheme()
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'))
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(null)
  const [mode, setMode] = useState('form')

  const run = async (action) => {
    setBusy(true)
    setError(null)
    try {
      await action()
    } catch (e) {
      setError(e.message)
      setBusy(false)
    }
  }

  const submit = (event) => {
    event.preventDefault()
    if (!busy && !submitDisabled) run(onSubmit)
  }

  const remove = () => {
    if (window.confirm(deleteMessage ?? '삭제할까요? 되돌릴 수 없습니다.')) run(onDelete)
  }

  return (
    <Dialog open onClose={busy ? undefined : onClose} fullScreen={fullScreen} fullWidth maxWidth="sm">
      <DialogTitle sx={{ display: 'flex', alignItems: 'center', fontWeight: 700, pr: 1 }}>
        {title}
        <IconButton onClick={onClose} disabled={busy} aria-label="닫기" sx={{ ml: 'auto' }}>
          <CloseRounded />
        </IconButton>
      </DialogTitle>

      {aiTarget && (
        <Tabs value={mode} onChange={(_, next) => setMode(next)} variant="fullWidth" sx={{ px: 2 }}>
          <Tab value="form" label="직접 입력" />
          <Tab value="ai" label="AI로 입력" />
        </Tabs>
      )}

      {mode === 'ai' ? (
        <DialogContent dividers sx={{ flex: 1, pb: 'calc(16px + env(safe-area-inset-bottom))' }}>
          <AiImportPanel target={aiTarget} onDone={onClose} />
        </DialogContent>
      ) : (
        <Box component="form" onSubmit={submit} noValidate sx={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0 }}>
          <DialogContent dividers sx={{ flex: 1 }}>
            <Stack spacing={2.25} sx={{ pt: 0.5 }}>
              {error && <Alert severity="error">{error}</Alert>}
              {children}
            </Stack>
          </DialogContent>
          <DialogActions sx={{ px: 3, py: 2, pb: 'calc(16px + env(safe-area-inset-bottom))' }}>
            {onDelete && (
              <Button color="error" onClick={remove} disabled={busy} sx={{ mr: 'auto' }}>
                삭제
              </Button>
            )}
            <Button onClick={onClose} disabled={busy} color="inherit">
              취소
            </Button>
            <Button type="submit" variant="contained" disabled={busy || submitDisabled}>
              {submitLabel}
            </Button>
          </DialogActions>
        </Box>
      )}
    </Dialog>
  )
}
