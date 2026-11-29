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
 * @version 1.0, 기존 할 일 가져오기와 같은 복사용 JSON 코드 블록 안내
 * @see ChatGptImportPanel
 */
export default function DevAssignmentDialog({ onClose, onDone }) {
  const [mode, setMode] = useState('briefing')
  const [topic, setTopic] = useState('')
  const [startDate, setStartDate] = useState(todayString)
  const [copyStatus, setCopyStatus] = useState('')
  const requestedTopic = topic.trim()
  const prompt = startDate ? [
    '너는 "Seulgae Odyssey" 앱의 개발 과제 입력 도우미다.',
    '슬개기술연구소 프로젝트의 개발 과제를 실제 실행 순서대로 3~5개의 할 일로 나누고, 앱에 바로 붙여넣을 수 있는 JSON으로 답한다.',
    '',
    '## 출력 규칙 (반드시 지킬 것)',
    '1. 답변은 ```json 코드 블록 하나만 출력한다. 코드 블록 앞뒤에 설명이나 인사말을 쓰지 않는다.',
    '2. 코드 블록에는 {"version": 1, "todos": [...]} 형태의 유효한 JSON 객체 하나만 넣는다. 다른 최상위 키, 주석, 줄 끝 쉼표는 넣지 않는다.',
    '3. todos 항목마다 title, startDate, dueDate, priority, memo를 모두 포함한다. 과제 추천 이유와 일정 산정 근거는 memo에만 적는다.',
    '4. 추가 질문을 하지 말고, 주제가 미정이면 아래 규칙에 따라 과제를 하나 선정해 바로 JSON을 출력한다.',
    '',
    '## 입력',
    requestedTopic
      ? `주제: ${requestedTopic}`
      : '주제: 미정. 슬개기술연구소의 게임 기능을 대상으로 혼자 끝낼 수 있는 개선 과제 하나를 추천해 줘. 현재 구현을 확인할 자료가 없으면 버그나 기능이 있다고 단정하지 말고, 첫 할 일에 구현 현황 확인을 포함해 줘.',
    `과제 시작 가능일: ${startDate}`,
    '',
    '## 일정과 할 일 작성 규칙',
    '- 기술 난이도, 예상 작업량, 선행 관계와 검증 시간을 평가해 각 할 일의 시작일과 마감일을 직접 정한다. 마지막 할 일의 마감일이 전체 과제 마감일이다.',
    '- 하루에 사용할 수 있는 시간이 주어지지 않으면 합리적인 작업 가능 시간을 가정하고, 첫 항목의 memo에 그 가정을 적는다.',
    '- startDate와 dueDate는 YYYY-MM-DD로 작성한다. 시작 가능일보다 앞선 날짜를 쓰지 않고, 각 시작일은 해당 마감일과 같거나 앞서야 한다. 하루 작업은 두 날짜가 같다.',
    '- 선행 작업이 필요한 항목은 앞 항목이 끝나기 전에 시작하지 않는다. 같은 날 순서대로 끝낼 수 있으면 같은 날짜를 사용한다.',
    '- title은 200자 이하로 쓰고 priority는 HIGH, MEDIUM, LOW 중 하나로 지정한다.',
    '- memo는 2000자 이하의 과제 정의서로 작성한다. "### 목표", "### 작업 범위", "### 난이도와 예상 시간", "### 완료 기준" 순으로 나눈다.',
    '- 각 제목과 본문은 JSON 문자열에서 \\n으로 줄을 나눈다. 작업 범위와 완료 기준은 "- "로 시작하는 목록을 사용한다.',
    '- 완료 기준에는 테스트 대상과 확인할 결과를 적는다. 확인되지 않은 내용은 가정이라고 표시한다.',
    ...(!requestedTopic ? ['- 첫 할 일의 "### 목표" 본문에 추천 과제명과 추천 이유를 적고, 각 title에 어떤 개발 과제에 해당하는지 드러낸다.'] : []),
    '',
    '## 출력 예시 (제목과 날짜는 실제 과제에 맞게 바꾼다)',
    '```json',
    JSON.stringify({
      version: 1,
      todos: [
        { title: '재시작 동작 조사', startDate: '2026-12-01', dueDate: '2026-12-01', priority: 'MEDIUM', memo: '### 목표\n현재 재시작 동작을 확인한다.\n\n### 작업 범위\n- 게임 한 개의 시작부터 종료까지 확인한다.\n\n### 난이도와 예상 시간\n낮음 · 30분 · 기존 동작 조사\n\n### 완료 기준\n- 재현 단계와 기대 결과를 기록한다.' },
        { title: '재시작 시 상태 초기화 구현', startDate: '2026-12-02', dueDate: '2026-12-03', priority: 'HIGH', memo: '### 목표\n독립적인 새 게임을 시작한다.\n\n### 작업 범위\n- 점수와 라운드 초기화 처리\n\n### 난이도와 예상 시간\n중간 · 2시간 · 상태 전환 변경\n\n### 완료 기준\n- 재시작하면 점수와 라운드가 초기 상태로 돌아온다.' },
        { title: '재시작 회귀 테스트', startDate: '2026-12-03', dueDate: '2026-12-03', priority: 'MEDIUM', memo: '### 목표\n기존 시작 흐름을 검증한다.\n\n### 작업 범위\n- 첫 시작과 연속 재시작 테스트\n\n### 난이도와 예상 시간\n중간 · 1시간 · 두 경로 검증\n\n### 완료 기준\n- 두 경로에서 모두 새 게임을 정상적으로 시작한다.' },
      ],
    }, null, 2),
    '```',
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
