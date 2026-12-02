import { useState } from 'react'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Stack from '@mui/material/Stack'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import { applyIncidentVerification, fetchIncidentVerifyPrompt } from '../../api/odyssey.js'
import PromptPasteSteps, { ProblemAlert } from '../../components/common/PromptPasteSteps.jsx'

/**
 * 장애 조치 검증 팝업. 검증 프롬프트(티켓·봉인된 정답·내 보고서)를 실습 저장소의 코딩 AI 에 보내고,
 * 판정 결과(JSON)를 붙여넣는다. PASS 면 과제가 완료되고 해설이 열린다.
 * @author seulgae
 * @version 1.0, 장애 과제 (SM 유지보수 실습)
 * @param {object} props
 * @param {number} props.incidentId 장애 과제 ID
 * @param {() => void} props.onClose 닫기
 * @param {(incident: object) => void} props.onSaved 저장한 뒤 (장애 과제 상세)
 */
export default function IncidentVerifyDialog({ incidentId, onClose, onSaved }) {
  const theme = useTheme()
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'))
  const [rawText, setRawText] = useState('')
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  const save = async () => {
    setBusy(true)
    setError(null)
    try {
      onSaved(await applyIncidentVerification(incidentId, rawText))
    } catch (e) {
      setError(e)
    } finally {
      setBusy(false)
    }
  }

  return (
    <Dialog open onClose={busy ? undefined : onClose} fullScreen={fullScreen} fullWidth maxWidth="sm">
      <DialogTitle>검증 받기</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2}>
          {error && <ProblemAlert error={error} />}
          <PromptPasteSteps
            copyTitle="검증 프롬프트 복사 → 실습 저장소의 코딩 AI 에 붙여넣기"
            copyHelp="AI 가 코드를 고치지 않고, 내 조치가 원인을 없앴는지·빌드와 증상 테스트·전후 수치를 확인해 판정해요. 장애 보고서를 먼저 저장해 두면 함께 리뷰받아요."
            loadPrompt={async () => (await fetchIncidentVerifyPrompt(incidentId)).prompt}
            disabled={busy}
            rawText={rawText}
            onRawText={setRawText}
            placeholder={'```json\n{"version": 1, "verification": {...}}\n```'}
            onError={setError}
          />
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button color="inherit" onClick={onClose} disabled={busy}>닫기</Button>
        <Button variant="contained" onClick={save} disabled={busy || !rawText.trim()}>판정 반영</Button>
      </DialogActions>
    </Dialog>
  )
}
