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
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import { DATA_CHANGED_EVENT } from '../../api/client.js'
import { applyImport, previewImport } from '../../api/odyssey.js'
import ImportPreview from './ImportPreview.jsx'
import PromptDialog from './PromptDialog.jsx'

/**
 * ChatGPT 답변 붙여넣기 → 미리보기(정형화) → 저장
 * 1단계 paste: 답변 원문 붙여넣기
 * 2단계 preview: 어느 테이블에 무엇이 추가/수정되는지 확인
 * 3단계 done: 저장 결과
 */
export default function ImportDialog({ onClose }) {
  const theme = useTheme()
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'))
  const [step, setStep] = useState('paste')
  const [rawText, setRawText] = useState('')
  const [preview, setPreview] = useState(null)
  const [result, setResult] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  const [promptOpen, setPromptOpen] = useState(false)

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

  const pasteFromClipboard = () =>
    run(async () => {
      setRawText(await navigator.clipboard.readText())
    })

  const showPreview = () =>
    run(async () => {
      setPreview(await previewImport(rawText))
      setStep('preview')
    })

  const save = () =>
    run(async () => {
      setResult(await applyImport(rawText))
      setStep('done')
      window.dispatchEvent(new Event(DATA_CHANGED_EVENT))
    })

  const canSave = preview && preview.errors.length === 0 && preview.createCount + preview.updateCount > 0

  return (
    <>
      <Dialog open onClose={busy ? undefined : onClose} fullScreen={fullScreen} fullWidth maxWidth="sm">
        <DialogTitle sx={{ display: 'flex', alignItems: 'center', fontWeight: 700, pr: 1 }}>
          {step === 'preview' ? '저장 전 확인' : 'ChatGPT 붙여넣기'}
          <IconButton onClick={onClose} disabled={busy} aria-label="닫기" sx={{ ml: 'auto' }}>
            <CloseRounded />
          </IconButton>
        </DialogTitle>

        <DialogContent dividers>
          {error && (
            <Alert severity="error" sx={{ mb: 2 }}>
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

          {step === 'paste' && (
            <Stack spacing={2}>
              <Typography variant="body2" color="text.secondary">
                ChatGPT 에 오늘 한 일·학습·지원 소식을 말하고, 받은 답변(JSON 코드 블록)을 통째로 붙여넣으세요. 앞뒤
                설명 문장이 섞여 있어도 괜찮습니다.
              </Typography>
              <TextField
                label="ChatGPT 답변"
                value={rawText}
                onChange={(event) => setRawText(event.target.value)}
                multiline
                minRows={fullScreen ? 12 : 10}
                maxRows={20}
                placeholder={'```json\n{ "version": 1, "todos": [ ... ], "studies": [ ... ], "jobApplications": [ ... ] }\n```'}
                slotProps={{ htmlInput: { style: { fontFamily: 'monospace', fontSize: 13 } } }}
                autoFocus
              />
              <Stack direction="row" spacing={1}>
                <Button size="small" variant="outlined" onClick={pasteFromClipboard} disabled={busy}>
                  클립보드에서 붙여넣기
                </Button>
                <Button size="small" onClick={() => setPromptOpen(true)}>
                  ChatGPT 프롬프트 보기
                </Button>
              </Stack>
            </Stack>
          )}

          {step === 'preview' && preview && <ImportPreview preview={preview} />}

          {step === 'done' && result && (
            <Stack spacing={1} sx={{ py: 3, alignItems: 'center', textAlign: 'center' }}>
              <Typography variant="h6">저장했습니다</Typography>
              <Typography color="text.secondary">
                신규 {result.createdCount}건 · 수정 {result.updatedCount}건이 반영되었습니다.
              </Typography>
            </Stack>
          )}
        </DialogContent>

        <DialogActions sx={{ px: 3, py: 2, pb: 'calc(16px + env(safe-area-inset-bottom))' }}>
          {step === 'paste' && (
            <>
              <Button onClick={onClose} color="inherit">
                취소
              </Button>
              <Button variant="contained" onClick={showPreview} disabled={busy || rawText.trim() === ''}>
                미리보기
              </Button>
            </>
          )}
          {step === 'preview' && (
            <>
              <Button
                onClick={() => {
                  setStep('paste')
                  setError(null)
                }}
                color="inherit"
                disabled={busy}
                sx={{ mr: 'auto' }}
              >
                다시 붙여넣기
              </Button>
              <Button variant="contained" onClick={save} disabled={busy || !canSave}>
                {canSave
                  ? `${preview.createCount + preview.updateCount}건 저장`
                  : preview?.errors.length > 0
                    ? `오류 ${preview.errors.length}건 수정 필요`
                    : '바뀌는 내용 없음'}
              </Button>
            </>
          )}
          {step === 'done' && (
            <Button variant="contained" onClick={onClose}>
              확인
            </Button>
          )}
        </DialogActions>
      </Dialog>

      {promptOpen && <PromptDialog onClose={() => setPromptOpen(false)} />}
    </>
  )
}
