import { useState } from 'react'
import CheckCircleRounded from '@mui/icons-material/CheckCircleRounded'
import CancelRounded from '@mui/icons-material/CancelRounded'
import StickyNote2Outlined from '@mui/icons-material/StickyNote2Outlined'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import ButtonBase from '@mui/material/ButtonBase'
import Card from '@mui/material/Card'
import Chip from '@mui/material/Chip'
import Collapse from '@mui/material/Collapse'
import IconButton from '@mui/material/IconButton'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Tooltip from '@mui/material/Tooltip'
import Typography from '@mui/material/Typography'
import { alpha } from '@mui/material/styles'
import { submitAnswer } from '../../api/odyssey.js'
import { tokens } from '../../app/theme.js'

const GOOD = tokens.success
const BAD = tokens.danger

function Explanation({ question }) {
  return (
    <Stack spacing={1} sx={{ p: 1.5, borderRadius: `${tokens.radiusBlock}px`, bgcolor: tokens.surfaceSoft }}>
      {question.type === 'CHOICE' ? (
        <Typography variant="body2" sx={{ fontWeight: 700 }}>
          정답: {question.answerNo}번 {question.options[question.answerNo - 1]}
        </Typography>
      ) : (
        <>
          <Typography variant="body2" sx={{ fontWeight: 700 }}>
            모범답안
          </Typography>
          <Typography variant="body2" sx={{ whiteSpace: 'pre-wrap' }}>
            {question.modelAnswer}
          </Typography>
          {question.criteria.length > 0 && (
            <>
              <Typography variant="body2" sx={{ fontWeight: 700, pt: 0.5 }}>
                채점 기준
              </Typography>
              <Box component="ul" sx={{ m: 0, pl: 2.5, fontSize: 14 }}>
                {question.criteria.map((criterion) => (
                  <li key={criterion}>{criterion}</li>
                ))}
              </Box>
            </>
          )}
        </>
      )}
      {question.explanation && (
        <Typography variant="body2" color="text.secondary" sx={{ whiteSpace: 'pre-wrap' }}>
          {question.explanation}
        </Typography>
      )}
    </Stack>
  )
}

/**
 * 문제 카드
 * - 객관식: 보기를 누르면 바로 채점(구독 중일 때 저장), 정답·해설 표시
 * - 서술형: 답 쓰기 → 제출, 답 보기(모범답안·채점 기준), AI 채점 결과 표시
 * - 메모 버튼: 이 문제를 맥락으로 모르는 내용을 메모한다 (구독 중일 때)
 * 구독 전에는 풀어 볼 수는 있지만 저장되지 않는다. (답 보기 가능)
 * @author seulgae
 * @version 1.0, 문제집 서재
 */
export default function QuestionCard({ question, subscribed, onSubmitted, onMemo }) {
  const mine = question.myAnswer
  const [localChoice, setLocalChoice] = useState(null)
  const [text, setText] = useState(mine?.text ?? '')
  const [showAnswer, setShowAnswer] = useState(false)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  const choice = subscribed ? mine?.choiceNo ?? null : localChoice
  const answered = choice != null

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

  const pick = (no) => {
    if (!subscribed) {
      setLocalChoice(no)
      return
    }
    run(async () => {
      await submitAnswer(question.id, { choiceNo: no })
      onSubmitted()
    })
  }

  const submitText = () =>
    run(async () => {
      await submitAnswer(question.id, { text })
      onSubmitted()
    })

  return (
    <Card sx={{ p: { xs: 2, sm: 2.5 } }}>
      <Stack spacing={1.5}>
        <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
          <Chip size="small" label={`Q${question.seq}`} color="primary" variant="outlined" />
          <Chip size="small" label={question.type === 'CHOICE' ? '객관식' : '서술형'} />
          <Box sx={{ flex: 1 }} />
          {question.type === 'ESSAY' && mine?.text != null && (
            <Chip
              size="small"
              label={mine.score == null ? '채점 대기' : `${mine.score}점`}
              color={mine.score == null ? 'default' : mine.correct ? 'primary' : 'error'}
            />
          )}
          {subscribed && onMemo && (
            <Tooltip title="이 문제에 메모">
              <IconButton size="small" aria-label="이 문제에 메모" onClick={() => onMemo(question)}>
                <StickyNote2Outlined fontSize="small" />
              </IconButton>
            </Tooltip>
          )}
        </Stack>
        <Typography variant="subtitle1" sx={{ fontWeight: 700, lineHeight: 1.5, whiteSpace: 'pre-wrap' }}>
          {question.question}
        </Typography>

        {error && <Alert severity="error">{error.message}</Alert>}

        {question.type === 'CHOICE' && (
          <Stack spacing={1}>
            {question.options.map((option, index) => {
              const no = index + 1
              const isAnswer = no === question.answerNo
              const isPicked = no === choice
              const color = answered && isAnswer ? GOOD : answered && isPicked ? BAD : null
              return (
                <ButtonBase
                  key={no}
                  onClick={() => pick(no)}
                  disabled={busy}
                  sx={{
                    justifyContent: 'flex-start',
                    textAlign: 'left',
                    gap: 1,
                    px: 1.5,
                    py: 1.25,
                    borderRadius: `${tokens.radiusBlock}px`,
                    border: 1,
                    borderColor: color ?? 'divider',
                    bgcolor: color ? alpha(color, 0.08) : 'transparent',
                    fontSize: 15,
                  }}
                >
                  <Box component="span" sx={{ fontWeight: 800, color: color ?? 'text.secondary', minWidth: 18 }}>
                    {no}
                  </Box>
                  <Box component="span" sx={{ flex: 1 }}>
                    {option}
                  </Box>
                  {answered && isAnswer && <CheckCircleRounded fontSize="small" sx={{ color: GOOD }} />}
                  {answered && isPicked && !isAnswer && <CancelRounded fontSize="small" sx={{ color: BAD }} />}
                </ButtonBase>
              )
            })}
            {answered && (
              <Typography variant="body2" sx={{ fontWeight: 700, color: choice === question.answerNo ? GOOD : BAD }}>
                {choice === question.answerNo ? '정답입니다' : '오답입니다. 다른 보기를 눌러 다시 풀 수 있어요.'}
              </Typography>
            )}
          </Stack>
        )}

        {question.type === 'ESSAY' && (
          <Stack spacing={1}>
            <TextField
              multiline
              minRows={3}
              placeholder={subscribed ? '답을 써 보세요' : '구독하면 답안을 저장하고 AI 채점을 받을 수 있어요'}
              value={text}
              onChange={(event) => setText(event.target.value)}
              disabled={!subscribed || busy}
              slotProps={{ htmlInput: { maxLength: 5000 } }}
            />
            {subscribed && (
              <Box>
                <Button
                  variant="contained"
                  size="small"
                  onClick={submitText}
                  disabled={busy || !text.trim() || text.trim() === (mine?.text ?? '')}
                >
                  {mine?.text != null ? '다시 제출' : '제출'}
                </Button>
              </Box>
            )}
            {mine?.feedback && (
              <Alert severity={mine.correct ? 'success' : 'warning'} sx={{ whiteSpace: 'pre-wrap' }}>
                {mine.feedback}
              </Alert>
            )}
          </Stack>
        )}

        <Box>
          <Button size="small" onClick={() => setShowAnswer((open) => !open)}>
            {showAnswer ? '답 숨기기' : '답 보기'}
          </Button>
        </Box>
        <Collapse in={showAnswer || (question.type === 'CHOICE' && answered)} unmountOnExit>
          <Explanation question={question} />
        </Collapse>
      </Stack>
    </Card>
  )
}
