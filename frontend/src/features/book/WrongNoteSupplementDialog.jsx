import { useState } from 'react'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Checkbox from '@mui/material/Checkbox'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import FormControlLabel from '@mui/material/FormControlLabel'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import { applyWrongNoteSupplement, fetchWrongNotePrompt } from '../../api/odyssey.js'
import PromptPasteSteps, { ProblemAlert } from '../../components/common/PromptPasteSteps.jsx'

/**
 * 오답 노트 AI 보완 팝업 (ChatGPT·Gemini·Claude 등 어떤 AI 든).
 * ① 틀린 문제·내 오답 노트·관련 메모로 만든 프롬프트 복사 → AI 에 붙여넣기
 * ② AI 가 준 결과(```json)를 붙여넣으면 문제마다 보완이 저장된다
 * @author seulgae
 * @version 1.0, 문제집 오답 노트
 * @see "WrongNotesPage"
 * @param {object} props
 * @param {number} props.bookId 책 ID
 * @param {number} props.pendingCount 보완을 (다시) 받을 문제 수
 * @param {() => void} props.onClose 닫기
 * @param {() => void} props.onApplied 저장한 뒤
 */
export default function WrongNoteSupplementDialog({ bookId, pendingCount, onClose, onApplied }) {
  const theme = useTheme()
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'))
  const [all, setAll] = useState(pendingCount === 0)
  const [rawText, setRawText] = useState('')
  const [done, setDone] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  const loadPrompt = async () => {
    const { prompt, itemCount } = await fetchWrongNotePrompt(bookId, all)
    if (itemCount === 0) throw new Error('보완받을 틀린 문제가 없어요.')
    return prompt
  }

  const apply = async () => {
    setBusy(true)
    setError(null)
    try {
      const result = await applyWrongNoteSupplement(bookId, rawText)
      setDone(result.savedCount)
      onApplied()
    } catch (e) {
      setError(e)
    } finally {
      setBusy(false)
    }
  }

  return (
    <Dialog open onClose={busy ? undefined : onClose} fullScreen={fullScreen} fullWidth maxWidth="sm">
      <DialogTitle>AI 에게 오답 노트 보완받기</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2}>
          {error && <ProblemAlert error={error} />}
          {done != null ? (
            <Alert severity="success">문제 {done}개에 AI 보완을 저장했어요. 노트 아래에서 확인하세요.</Alert>
          ) : (
            <>
              <Typography variant="body2" color="text.secondary">
                내가 쓴 오답 노트를 기준으로 왜 틀렸는지, 핵심 개념, 노트에서 고칠 점, 확인 질문을 받아요.
                노트를 안 쓴 문제는 오답 정리 초안을 받아요.
              </Typography>
              <FormControlLabel
                control={<Checkbox checked={all} onChange={(event) => setAll(event.target.checked)} />}
                label={all ? '틀린 문제 모두 다시 보완받기' : `보완이 필요한 문제만 (${pendingCount}개)`}
              />
              <PromptPasteSteps
                copyTitle="프롬프트 복사 → 사용하는 AI(ChatGPT·Gemini·Claude 등)에 붙여넣기"
                loadPrompt={loadPrompt}
                disabled={busy}
                rawText={rawText}
                onRawText={setRawText}
                placeholder={'```json\n{"version": 1, "supplements": [...]}\n```'}
                onError={setError}
                pasteTitle="AI 가 준 결과 붙여넣기"
              />
            </>
          )}
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button color="inherit" onClick={onClose} disabled={busy}>닫기</Button>
        {done == null && (
          <Button variant="contained" onClick={apply} disabled={busy || !rawText.trim()}>보완 반영</Button>
        )}
      </DialogActions>
    </Dialog>
  )
}
