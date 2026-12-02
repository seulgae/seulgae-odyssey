import { useState } from 'react'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import { createIncident, fetchIncidentCreatePrompt } from '../../api/odyssey.js'
import PromptPasteSteps, { ProblemAlert } from '../../components/common/PromptPasteSteps.jsx'
import { INCIDENT_DIFFICULTIES, INCIDENT_TYPES } from './incidentMeta.js'

/**
 * 장애 과제 만들기 팝업. 개발 과제 상세에서 열고, 그 과제 정의서를 바탕으로 출제한다.
 * 유형·난이도를 고르고 출제 프롬프트를 복사해 실습 저장소(seulgae-review-project)의 코딩 AI 에 보내면,
 * AI 가 기능을 만들고 장애를 심은 뒤 민원 티켓(JSON)을 준다. 붙여넣으면 개발 과제로 등록된다.
 * @author seulgae
 * @version 1.1, 과제 정의서 바탕 출제
 * @see "DevAssignmentDetailPage"
 * @param {object} props
 * @param {{ id: number, title: string }} props.source 바탕이 되는 개발 과제
 * @param {() => void} props.onClose 닫기
 * @param {(incident: object) => void} props.onCreated 등록한 뒤 (장애 과제 상세)
 */
export default function IncidentCreateDialog({ source, onClose, onCreated }) {
  const theme = useTheme()
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'))
  const [type, setType] = useState('ANY')
  const [difficulty, setDifficulty] = useState('EASY')
  const [focus, setFocus] = useState('')
  const [rawText, setRawText] = useState('')
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  const register = async () => {
    setBusy(true)
    setError(null)
    try {
      onCreated(await createIncident(type, difficulty, rawText, source.id))
    } catch (e) {
      setError(e)
    } finally {
      setBusy(false)
    }
  }

  return (
    <Dialog open onClose={busy ? undefined : onClose} fullScreen={fullScreen} fullWidth maxWidth="sm">
      <DialogTitle>장애 과제 만들기</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2.25}>
          {error && <ProblemAlert error={error} />}
          <Alert severity="success" icon={false}>
            과제 정의서 <b>「{source.title}」</b>의 기능·개념을 바탕으로 장애를 만들어요.
          </Alert>
          <Alert severity="info">
            실습 저장소 <b>seulgae-review-project</b> 에서 코딩 AI(Claude Code 등)에 프롬프트를 보내세요.
            AI 가 새 브랜치에 기능을 만들고 장애를 심은 뒤 민원 티켓만 줘요. 정답은 봉인돼 오고, 작업 중 AI 화면은 보지 않는 게 좋아요.
          </Alert>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.25}>
            <TextField select size="small" label="장애 유형" value={type} sx={{ flex: 1 }}
              onChange={(event) => setType(event.target.value)}>
              {INCIDENT_TYPES.map((t) => <MenuItem key={t.value} value={t.value}>{t.label}</MenuItem>)}
            </TextField>
            <TextField select size="small" label="난이도" value={difficulty} sx={{ minWidth: 150 }}
              onChange={(event) => setDifficulty(event.target.value)}
              helperText={INCIDENT_DIFFICULTIES.find((d) => d.value === difficulty)?.description}>
              {INCIDENT_DIFFICULTIES.map((d) => <MenuItem key={d.value} value={d.value}>{d.label}</MenuItem>)}
            </TextField>
          </Stack>
          <TextField size="small" label="추가 요청 (선택)" value={focus} placeholder="예: 게시판 기능으로, MyBatis 동적 SQL 이 들어가게"
            onChange={(event) => setFocus(event.target.value)} slotProps={{ htmlInput: { maxLength: 500 } }} />
          <PromptPasteSteps
            copyTitle="출제 프롬프트 복사 → 실습 저장소의 코딩 AI 에 붙여넣기"
            loadPrompt={async () => (await fetchIncidentCreatePrompt(type, difficulty, focus, source.id)).prompt}
            disabled={busy}
            rawText={rawText}
            onRawText={setRawText}
            placeholder={'```json\n{"version": 1, "incident": {...}}\n```'}
            onError={setError}
          />
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button color="inherit" onClick={onClose} disabled={busy}>닫기</Button>
        <Button variant="contained" onClick={register} disabled={busy || !rawText.trim()}>티켓 등록</Button>
      </DialogActions>
    </Dialog>
  )
}
