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
import { applyGrades, fetchGradingPrompt } from '../../api/odyssey.js'
import { tokens } from '../../app/theme.js'

function workLabel(prompt) {
  const parts = []
  if (prompt.pendingCount > 0) parts.push(`서술형 답안 ${prompt.pendingCount}개 채점`)
  if (prompt.pendingMemoCount > 0) parts.push(`메모 ${prompt.pendingMemoCount}개 설명`)
  return parts.join(' · ')
}

function doneMessage(result) {
  const parts = []
  if (result.gradedCount > 0) parts.push(`답안 ${result.gradedCount}개의 점수`)
  if (result.explainedCount > 0) parts.push(`메모 ${result.explainedCount}개의 설명`)
  return `${parts.join('와 ')}을 저장했습니다.`
}

/**
 * AI 채점 팝업 (ChatGPT·Gemini·Claude 등 어떤 AI 든)
 * ① 채점 대기 서술형 답안과 설명 대기 메모로 만든 프롬프트 복사 → AI 에 붙여넣기
 * ② AI 가 준 결과(```json)를 붙여넣고 반영 (점수 + 메모 설명)
 * @author seulgae
 * @version 1.1, 문제집 메모
 */
export default function GradingDialog({ bookId, onClose, onGraded }) {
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
    fetchGradingPrompt(bookId).then(
      (data) => alive && setPrompt(data),
      (e) => alive && setError(e),
    )
    return () => {
      alive = false
    }
  }, [bookId])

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

  const hasWork = prompt != null && (prompt.pendingCount > 0 || prompt.pendingMemoCount > 0)

  const copy = () =>
    run(async () => {
      await navigator.clipboard.writeText(prompt.prompt)
      setCopied(true)
    })

  const apply = () =>
    run(async () => {
      const result = await applyGrades(bookId, rawText)
      setDone(result)
      onGraded()
    })

  return (
    <Dialog open onClose={busy ? undefined : onClose} fullScreen={fullScreen} fullWidth maxWidth="sm">
      <DialogTitle>AI 채점</DialogTitle>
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
          {done != null && <Alert severity="success">{doneMessage(done)}</Alert>}
          {prompt && !hasWork && done == null && (
            <Typography color="text.secondary">
              채점을 기다리는 서술형 답안도, 설명을 기다리는 메모도 없습니다. 서술형 문제에 답을 내거나 메모를 남겨 보세요.
            </Typography>
          )}
          {prompt && hasWork && done == null && (
            <>
              <Stack spacing={1}>
                <Typography variant="subtitle2">① 프롬프트 복사 → 사용하는 AI(ChatGPT·Gemini·Claude 등)에 붙여넣기</Typography>
                <Typography variant="body2" color="text.secondary">
                  {workLabel(prompt)}
                </Typography>
                <Box>
                  <Button
                    variant="contained"
                    size="small"
                    startIcon={copied ? <CheckRounded /> : <ContentCopyRounded />}
                    onClick={copy}
                    disabled={busy}
                  >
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
                  placeholder={'```json\n{"version": 1, "grades": [...], "notes": [...]}\n```'}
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
        <Button color="inherit" onClick={onClose} disabled={busy}>
          닫기
        </Button>
        {prompt && hasWork && done == null && (
          <Button variant="contained" onClick={apply} disabled={busy || !rawText.trim()}>
            결과 반영
          </Button>
        )}
      </DialogActions>
    </Dialog>
  )
}
