import { useState } from 'react'
import CodeRounded from '@mui/icons-material/CodeRounded'
import ContentCopyRounded from '@mui/icons-material/ContentCopyRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Dialog from '@mui/material/Dialog'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/authContext.js'
import PageHeader from '../components/common/PageHeader.jsx'
import ChatGptImportPanel from '../features/import/ChatGptImportPanel.jsx'
import { todayString } from '../utils/date.js'

/**
 * 개발 과제 주제와 마감일을 AI에 전달할 브리핑 프롬프트로 정리한다.
 * @author seulgae
 * @version 1.0, 브리핑 결과를 해야 할 일로 가져오는 흐름 연결
 * @see "AppRoutes"
 */
export default function DevAssignmentsPage() {
  const { requireLogin } = useAuth()
  const navigate = useNavigate()
  const [topic, setTopic] = useState('')
  const [dueDate, setDueDate] = useState(todayString)
  const [copyStatus, setCopyStatus] = useState('')
  const [importOpen, setImportOpen] = useState(false)
  const prompt = topic.trim() && dueDate ? [
    '슬개기술연구소 프로젝트에서 취업 준비 기간에 실무 역량을 유지할 개발 과제 하나를 브리핑해 줘.',
    `주제: ${topic.trim()}`,
    `마감일: ${dueDate}`,
    '마감일까지 끝낼 수 있는 작업 3~5개를 실행 순서대로 작성해 줘. 항목마다 제목은 200자 이하, 메모는 2000자 이하로 써 줘.',
    '각 할 일의 dueDate는 오늘부터 과제 마감일 사이의 YYYY-MM-DD로 쓰고, 마감일이 이미 지났다면 입력한 날짜를 써 줘.',
    'memo에 예상 소요 시간과 검증 가능한 완료 기준을 적고, 확인하지 못한 부분은 가정으로 표시해 줘.',
    '답변은 JSON 코드 블록 하나로만 출력해 줘. 아래 예시와 같은 키를 사용하고 예시 내용은 실제 과제에 맞게 바꿔 줘.',
    '```json',
    JSON.stringify({ version: 1, todos: [{ title: '[주제] 재현 절차 정리', dueDate, priority: 'MEDIUM', completed: false, memo: '예상 30분. 완료 기준: 재현 단계와 기대 결과를 기록한다.' }] }, null, 2),
    '```',
  ].join('\n') : ''

  /** 현재 브리핑을 클립보드에 복사하고 결과를 표시한다. */
  const copyPrompt = async () => {
    try {
      await navigator.clipboard.writeText(prompt)
      setCopyStatus('브리핑을 복사했어요.')
    } catch {
      setCopyStatus('복사할 수 없어요. 브리핑 텍스트를 직접 선택해 복사해 주세요.')
    }
  }

  return (
    <>
      <PageHeader icon={CodeRounded} title="개발 과제" description="주제와 마감일을 정하고 AI에 전달할 브리핑을 만들어요." />
      <Card sx={{ maxWidth: 720, p: { xs: 2, sm: 3 } }}>
        <Stack spacing={2}>
          <TextField label="과제 주제" placeholder="예: 게임 결과 화면의 재시작 흐름 개선" value={topic}
            onChange={(event) => {
              setTopic(event.target.value)
              setCopyStatus('')
            }} />
          <TextField type="date" label="마감일" value={dueDate} slotProps={{ inputLabel: { shrink: true } }}
            onChange={(event) => {
              setDueDate(event.target.value)
              setCopyStatus('')
            }} />
          <TextField label="AI에 붙여넣을 브리핑" placeholder="과제 주제와 마감일을 입력하면 표시돼요."
            value={prompt} multiline minRows={5} slotProps={{ input: { readOnly: true } }} />
          <Box sx={{ display: 'flex', justifyContent: 'flex-end', flexWrap: 'wrap', gap: 1 }}>
            <Button variant="contained" startIcon={<ContentCopyRounded />} disabled={!prompt} onClick={copyPrompt}>
              브리핑 복사
            </Button>
            <Button variant="outlined" onClick={() => requireLogin() && setImportOpen(true)}>
              JSON으로 할 일 등록
            </Button>
          </Box>
          {copyStatus && <Alert severity="info">{copyStatus}</Alert>}
        </Stack>
      </Card>
      {importOpen && (
        <Dialog open onClose={() => setImportOpen(false)} fullWidth aria-labelledby="dev-assignment-import-title">
          <DialogTitle id="dev-assignment-import-title">개발 과제를 할 일로 등록</DialogTitle>
          <DialogContent>
            <ChatGptImportPanel target="TODO" pasteOnly onDone={() => navigate('/todos')} />
          </DialogContent>
        </Dialog>
      )}
    </>
  )
}
