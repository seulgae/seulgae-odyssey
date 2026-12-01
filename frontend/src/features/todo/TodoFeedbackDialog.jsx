import { useEffect, useState } from 'react'
import CheckRounded from '@mui/icons-material/CheckRounded'
import ContentCopyRounded from '@mui/icons-material/ContentCopyRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import { applyTodoFeedback, fetchTodoFeedbackPrompt } from '../../api/odyssey.js'
import { tokens } from '../../app/theme.js'

/**
 * 하루 회고 AI 피드백 팝업 (ChatGPT·Gemini·Claude 등 어떤 AI 든)
 * ① 오늘 완료한 일(완료 내용)·보류 중인 일(사유)로 만든 프롬프트 복사 → AI 에 붙여넣기
 * ② AI 가 준 결과(```json)를 붙여넣으면 할 일마다 피드백이 저장된다 (할 일 상세에서 확인)
 * @author seulgae
 * @version 1.0, 보류·완료 내용·AI 피드백
 */
export default function TodoFeedbackDialog({ onClose, onApplied }) {
  const theme = useTheme()
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'))
  const [prompt, setPrompt] = useState(null)
  const [copied, setCopied] = useState(false)
  const [rawText, setRawText] = useState('')
  const [done, setDone] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    let alive = true
    fetchTodoFeedbackPrompt().then(
      (data) => alive && setPrompt(data),
      (e) => alive && setError(e),
    )
    return () => {
      alive = false
    }
  }, [])

  const run = async (action) => {
    setBusy(true)
    setError(null)
    try {
      await action()
    } catch (e) {
      setError(e)
    } finally {
      setBusy(false)
    }
  }

  const hasWork = prompt != null && prompt.prompt !== ''

  const copy = () =>
    run(async () => {
      await navigator.clipboard.writeText(prompt.prompt)
      setCopied(true)
    })

  const apply = () =>
    run(async () => {
      const result = await applyTodoFeedback(rawText)
      setDone(result.savedCount)
      onApplied()
    })

  return (
    <Dialog open onClose={busy ? undefined : onClose} fullScreen={fullScreen} fullWidth maxWidth="sm">
      <DialogTitle>오늘 회고 AI 피드백</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2}>
          {error && (
            <Alert severity="error">
              {error.message}
              {error.details?.length > 0 && (
                <Box component="ul" sx={{ m: 0, mt: 0.5, pl: 2.5 }}>
                  {error.details.map((detail) => (
                    <li key={detail}>{detail}</li>
                  ))}
                </Box>
              )}
            </Alert>
          )}
          {!prompt && !error && <CircularProgress size={24} sx={{ alignSelf: 'center' }} />}
          {done != null && (
            <Alert severity="success">할 일 {done}개에 피드백을 저장했어요. 할 일을 눌러 상세에서 확인하세요.</Alert>
          )}
          {prompt && !hasWork && done == null && (
            <Typography color="text.secondary">
              오늘 완료한 할 일도, 보류 중인 할 일도 없어요. 할 일을 완료하고 완료 내용을 적어 두면 피드백을 받을 수 있어요.
            </Typography>
          )}
          {hasWork && done == null && (
            <>
              <Stack spacing={1}>
                <Typography variant="subtitle2">① 프롬프트 복사 → 사용하는 AI(ChatGPT·Gemini·Claude 등)에 붙여넣기</Typography>
                <Typography variant="body2" color="text.secondary">
                  오늘 완료 {prompt.completedCount}개 · 보류 중 {prompt.heldCount}개
                </Typography>
                <Box>
                  <Button variant="contained" size="small" startIcon={copied ? <CheckRounded /> : <ContentCopyRounded />}
                    onClick={copy} disabled={busy}>
                    {copied ? '복사했습니다' : '프롬프트 복사'}
                  </Button>
                </Box>
              </Stack>
              <Stack spacing={1}>
                <Typography variant="subtitle2">② AI 가 준 결과 붙여넣기</Typography>
                <TextField
                  multiline
                  minRows={5}
                  maxRows={12}
                  placeholder={'```json\n{"version": 1, "feedbacks": [...]}\n```'}
                  value={rawText}
                  onChange={(event) => setRawText(event.target.value)}
                  slotProps={{ htmlInput: { style: { fontFamily: tokens.fontMono, fontSize: 13 } } }}
                />
              </Stack>
            </>
          )}
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button color="inherit" onClick={onClose} disabled={busy}>닫기</Button>
        {hasWork && done == null && (
          <Button variant="contained" onClick={apply} disabled={busy || !rawText.trim()}>피드백 반영</Button>
        )}
      </DialogActions>
    </Dialog>
  )
}
