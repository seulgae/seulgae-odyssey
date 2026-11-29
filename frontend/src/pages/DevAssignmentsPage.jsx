import { useState } from 'react'
import CodeRounded from '@mui/icons-material/CodeRounded'
import ContentCopyRounded from '@mui/icons-material/ContentCopyRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import PageHeader from '../components/common/PageHeader.jsx'
import { todayString } from '../utils/date.js'

/**
 * 개발 과제 주제와 마감일을 AI에 전달할 브리핑 프롬프트로 정리한다.
 * @author seulgae
 * @version 1.0, 개발 과제 메뉴와 브리핑 초안 화면 추가
 * @see "AppRoutes"
 */
export default function DevAssignmentsPage() {
  const [topic, setTopic] = useState('')
  const [dueDate, setDueDate] = useState(todayString)
  const [copyStatus, setCopyStatus] = useState('')
  const prompt = topic.trim() && dueDate ? [
    '슬개기술연구소 프로젝트에서 취업 준비 기간에 실무 역량을 유지할 개발 과제 하나를 브리핑해 줘.',
    `주제: ${topic.trim()}`,
    `마감일: ${dueDate}`,
    '마감일까지 끝낼 수 있는 범위로 목표, 예상 소요 시간, 작업 순서, 검증할 수 있는 완료 기준을 작성해 줘.',
    '확인하지 못한 코드나 환경은 가정으로 표시하고, 시간이 부족하면 줄일 범위를 함께 제시해 줘.',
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
          <Box sx={{ display: 'flex', justifyContent: 'flex-end' }}>
            <Button variant="contained" startIcon={<ContentCopyRounded />} disabled={!prompt} onClick={copyPrompt}>
              브리핑 복사
            </Button>
          </Box>
          {copyStatus && <Alert severity="info">{copyStatus}</Alert>}
        </Stack>
      </Card>
    </>
  )
}
