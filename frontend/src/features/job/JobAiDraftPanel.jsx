import { useState } from 'react'
import AutoAwesomeRounded from '@mui/icons-material/AutoAwesomeRounded'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Collapse from '@mui/material/Collapse'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { buildJobPrompt, parseJobDraft } from './jobAiDraft.js'

/** 공고 프롬프트를 복사하고 AI 답변을 저장 전 입력란에 반영한다. */
export default function JobAiDraftPanel({ postingUrl, postingText, onApply }) {
  const [expanded, setExpanded] = useState(false)
  const [answer, setAnswer] = useState('')
  const [message, setMessage] = useState(null)

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(buildJobPrompt(postingUrl, postingText))
      setMessage({ severity: 'success', text: '프롬프트를 복사했어요. 사용하는 AI에 붙여넣어 주세요.' })
    } catch {
      setMessage({ severity: 'error', text: '프롬프트를 복사하지 못했어요. 브라우저의 클립보드 접근을 확인해 주세요.' })
    }
  }

  const apply = () => {
    try {
      onApply(parseJobDraft(answer))
      setAnswer('')
      setMessage(null)
      setExpanded(false)
    } catch (error) {
      setMessage({ severity: 'error', text: error.message })
    }
  }

  return (
    <Stack spacing={1}>
      <Button
        variant="outlined"
        startIcon={<AutoAwesomeRounded />}
        aria-expanded={expanded}
        onClick={() => setExpanded((open) => !open)}
        sx={{ alignSelf: 'flex-start' }}
      >
        AI JSON으로 보완
      </Button>
      <Collapse in={expanded}>
        <Stack spacing={1.25}>
          <Typography variant="body2" color="text.secondary">
            프롬프트를 AI에 붙여넣고 JSON 답변을 아래에 넣으세요. AI가 공고 링크를 읽지 못하면 공고 내용을 함께 붙여넣으세요.
          </Typography>
          <Button size="small" onClick={copy} sx={{ alignSelf: 'flex-start' }}>
            프롬프트 복사
          </Button>
          <TextField
            label="AI JSON 답변"
            value={answer}
            onChange={(event) => setAnswer(event.target.value)}
            multiline
            minRows={3}
          />
          {message && <Alert severity={message.severity}>{message.text}</Alert>}
          <Button variant="outlined" onClick={apply} disabled={!answer.trim()} sx={{ alignSelf: 'flex-end' }}>
            입력란에 반영
          </Button>
        </Stack>
      </Collapse>
    </Stack>
  )
}
