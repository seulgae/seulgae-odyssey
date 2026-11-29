import { useState } from 'react'
import ContentCopyRounded from '@mui/icons-material/ContentCopyRounded'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Stack from '@mui/material/Stack'
import Tab from '@mui/material/Tab'
import Tabs from '@mui/material/Tabs'
import TextField from '@mui/material/TextField'
import ChatGptImportPanel from '../import/ChatGptImportPanel.jsx'
import { todayString } from '../../utils/date.js'

/**
 * 개발 과제 브리핑과 JSON 가져오기를 제공하는 팝업.
 * @author seulgae
 * @version 1.0, 기간 브리핑과 개발 과제 전용 등록 추가
 * @see ChatGptImportPanel
 */
export default function DevAssignmentDialog({ onClose, onDone }) {
  const [mode, setMode] = useState('briefing')
  const [topic, setTopic] = useState('')
  const [startDate, setStartDate] = useState(todayString)
  const [dueDate, setDueDate] = useState(todayString)
  const [copyStatus, setCopyStatus] = useState('')
  const validPeriod = startDate && dueDate && startDate <= dueDate
  const prompt = topic.trim() && validPeriod ? [
    '슬개기술연구소 프로젝트의 개발 과제를 실행할 순서대로 3~5개 할 일로 나눠 줘.',
    `주제: ${topic.trim()}`,
    `과제 기간: ${startDate} ~ ${dueDate}`,
    '각 항목의 시작일(startDate)과 마감일(dueDate)은 과제 기간 안에서 YYYY-MM-DD로 지정해 줘. 하루 작업도 같은 날짜를 두 필드에 써 줘.',
    '제목은 200자 이하로 쓰고, 메모에는 예상 시간과 검증 가능한 완료 기준을 적어 줘.',
    '다음 구조의 JSON만 출력하고 예시 내용은 과제에 맞게 바꿔 줘.',
    JSON.stringify({ version: 1, todos: [{ title: '재현 절차 정리', startDate, dueDate, priority: 'MEDIUM', memo: '재현 단계와 기대 결과를 기록한다.' }] }, null, 2),
  ].join('\n') : ''

  /** 현재 브리핑을 클립보드로 복사한다. */
  const copyPrompt = async () => {
    try {
      await navigator.clipboard.writeText(prompt)
      setCopyStatus('브리핑을 복사했어요.')
    } catch {
      setCopyStatus('브리핑 텍스트를 직접 선택해 복사해 주세요.')
    }
  }

  return (
    <Dialog open onClose={onClose} fullWidth aria-labelledby="dev-assignment-title">
      <DialogTitle id="dev-assignment-title">개발 과제 추가</DialogTitle>
      <DialogContent>
        <Tabs value={mode} onChange={(_, value) => setMode(value)} aria-label="개발 과제 추가 방식" sx={{ mb: 2 }}>
          <Tab value="briefing" label="AI 브리핑" />
          <Tab value="import" label="JSON 등록" />
        </Tabs>
        {mode === 'briefing' ? (
          <Stack spacing={2}>
            <TextField label="과제 주제" value={topic} onChange={(event) => setTopic(event.target.value)} />
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1}>
              <TextField type="date" label="시작일" value={startDate} slotProps={{ inputLabel: { shrink: true } }}
                onChange={(event) => setStartDate(event.target.value)} />
              <TextField type="date" label="마감일" value={dueDate} slotProps={{ inputLabel: { shrink: true } }}
                onChange={(event) => setDueDate(event.target.value)} />
            </Stack>
            {startDate && dueDate && !validPeriod && <Alert severity="error">마감일은 시작일과 같거나 이후여야 해요.</Alert>}
            <TextField label="AI에 붙여넣을 브리핑" value={prompt} multiline minRows={4} maxRows={10}
              slotProps={{ input: { readOnly: true } }} />
            {copyStatus && <Alert severity="info">{copyStatus}</Alert>}
            <Button variant="contained" startIcon={<ContentCopyRounded />} disabled={!prompt} onClick={copyPrompt}>
              브리핑 복사
            </Button>
          </Stack>
        ) : <ChatGptImportPanel target="DEVELOPMENT" pasteOnly onDone={onDone} doneLabel="개발 과제 보기" />}
      </DialogContent>
    </Dialog>
  )
}
