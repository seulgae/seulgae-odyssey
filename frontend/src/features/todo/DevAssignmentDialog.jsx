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
 * @version 1.0, 주제가 없을 때 AI에 개발 과제 추천 요청
 * @see ChatGptImportPanel
 */
export default function DevAssignmentDialog({ onClose, onDone }) {
  const [mode, setMode] = useState('briefing')
  const [topic, setTopic] = useState('')
  const [startDate, setStartDate] = useState(todayString)
  const [copyStatus, setCopyStatus] = useState('')
  const requestedTopic = topic.trim()
  const prompt = startDate ? [
    '슬개기술연구소 프로젝트의 개발 과제를 실제 실행 순서대로 3~5개의 할 일로 나눠 줘.',
    requestedTopic
      ? `주제: ${requestedTopic}`
      : '주제: 미정. 슬개기술연구소의 게임 기능을 대상으로 혼자 끝낼 수 있는 개선 과제 하나를 추천해 줘. 현재 구현을 확인할 자료가 없으면 버그나 기능이 있다고 단정하지 말고, 첫 할 일에 구현 현황 확인을 포함해 줘.',
    `과제 시작 가능일: ${startDate}`,
    '',
    '작성 규칙',
    '- 기술 난이도, 예상 작업량, 선행 관계와 검증 시간을 평가해 각 할 일의 시작일과 마감일을 직접 정한다. 마지막 할 일의 마감일이 전체 과제 마감일이다.',
    '- 하루에 사용할 수 있는 시간이 주어지지 않으면 합리적인 작업 가능 시간을 가정하고, 첫 항목의 memo에 그 가정을 적는다.',
    '- startDate와 dueDate는 YYYY-MM-DD로 작성한다. 시작 가능일보다 앞선 날짜를 쓰지 않고, 각 시작일은 해당 마감일과 같거나 앞서야 한다. 하루 작업은 두 날짜가 같다.',
    '- 선행 작업이 필요한 항목은 앞 항목이 끝나기 전에 시작하지 않는다. 같은 날 순서대로 끝낼 수 있으면 같은 날짜를 사용한다.',
    '- title은 200자 이하로 쓰고 priority는 HIGH, MEDIUM, LOW 중 하나로 지정한다.',
    '- memo는 2000자 이하로 쓰고 난이도와 그 근거, 예상 소요 시간, 검증 가능한 완료 기준을 적는다.',
    ...(!requestedTopic ? ['- 첫 할 일의 memo에 추천한 과제명과 추천 이유를 적고, 각 title에 어떤 개발 과제에 해당하는지 드러낸다.'] : []),
    '',
    '출력 규칙',
    '- 유효한 JSON 객체 하나만 출력한다. Markdown 코드 블록, 백틱, 설명, 주석, 인사말을 포함하지 않는다.',
    '- 응답의 첫 문자는 {, 마지막 문자는 }여야 하며 JSON.parse()로 바로 파싱할 수 있어야 한다.',
    '- 아래 구조와 필드명을 그대로 사용하고 예시 값은 실제 과제에 맞게 바꾼다.',
    JSON.stringify({ version: 1, todos: [{ title: '재현 절차 정리', startDate, dueDate: startDate, priority: 'MEDIUM', memo: '난이도 낮음. 예상 30분. 완료 기준: 재현 단계와 기대 결과를 기록한다.' }] }, null, 2),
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
            <TextField label="과제 주제 (선택)" value={topic} onChange={(event) => setTopic(event.target.value)}
              helperText="비워두면 AI가 게임 개선 과제를 추천해요." />
            <TextField type="date" label="시작 가능일" value={startDate} slotProps={{ inputLabel: { shrink: true } }}
              helperText="AI가 과제 난이도와 작업량을 보고 마감일을 정해요."
              onChange={(event) => setStartDate(event.target.value)} />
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
