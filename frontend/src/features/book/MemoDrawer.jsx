import { useCallback, useEffect, useRef, useState } from 'react'
import AutoAwesomeRounded from '@mui/icons-material/AutoAwesomeRounded'
import CloseRounded from '@mui/icons-material/CloseRounded'
import DeleteOutlineRounded from '@mui/icons-material/DeleteOutlineRounded'
import SendRounded from '@mui/icons-material/SendRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Chip from '@mui/material/Chip'
import CircularProgress from '@mui/material/CircularProgress'
import Drawer from '@mui/material/Drawer'
import IconButton from '@mui/material/IconButton'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Tooltip from '@mui/material/Tooltip'
import Typography from '@mui/material/Typography'
import useMediaQuery from '@mui/material/useMediaQuery'
import { alpha, useTheme } from '@mui/material/styles'
import { createBookMemo, deleteBookMemo, fetchBookMemos } from '../../api/odyssey.js'
import { tokens } from '../../app/theme.js'

const MAX_LENGTH = 2000

function contextLabel(memo) {
  const parts = []
  if (memo.chapterTitle) parts.push(memo.chapterTitle)
  if (memo.questionSeq != null) parts.push(`Q${memo.questionSeq}`)
  return parts.join(' · ')
}

function timeLabel(value) {
  const date = new Date(value)
  return `${date.getMonth() + 1}/${date.getDate()} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

function MemoBubble({ memo, onDelete, busy }) {
  const theme = useTheme()
  const context = contextLabel(memo)
  return (
    <Stack spacing={0.75}>
      <Stack sx={{ alignItems: 'flex-end' }}>
        <Box
          sx={{
            maxWidth: '85%',
            px: 1.5,
            py: 1,
            borderRadius: '14px 14px 4px 14px',
            bgcolor: alpha(theme.palette.primary.main, 0.12),
          }}
        >
          <Typography variant="body2" sx={{ whiteSpace: 'pre-wrap', wordBreak: 'break-word' }}>
            {memo.content}
          </Typography>
        </Box>
        <Stack direction="row" spacing={0.5} sx={{ alignItems: 'center', mt: 0.25 }}>
          {context && (
            <Typography variant="caption" color="text.secondary">
              {context} ·
            </Typography>
          )}
          <Typography variant="caption" color="text.secondary">
            {timeLabel(memo.createdAt)}
          </Typography>
          <Tooltip title="메모 삭제">
            <span>
              <IconButton size="small" aria-label="메모 삭제" onClick={() => onDelete(memo)} disabled={busy} sx={{ p: 0.25 }}>
                <DeleteOutlineRounded sx={{ fontSize: 16 }} />
              </IconButton>
            </span>
          </Tooltip>
        </Stack>
      </Stack>
      {memo.explanation ? (
        <Stack direction="row" spacing={1} sx={{ alignItems: 'flex-start', maxWidth: '92%' }}>
          <AutoAwesomeRounded color="primary" sx={{ fontSize: 18, mt: 0.75 }} />
          <Box sx={{ px: 1.5, py: 1, borderRadius: '14px 14px 14px 4px', bgcolor: tokens.surfaceSoft }}>
            <Typography variant="caption" color="primary" sx={{ fontWeight: 700 }}>
              AI 설명
            </Typography>
            <Typography variant="body2" sx={{ whiteSpace: 'pre-wrap', wordBreak: 'break-word' }}>
              {memo.explanation}
            </Typography>
          </Box>
        </Stack>
      ) : (
        <Typography variant="caption" color="text.secondary" sx={{ pl: 0.5 }}>
          AI 채점 때 함께 설명받아요
        </Typography>
      )}
    </Stack>
  )
}

/**
 * 문제집 메모 대화창
 * 채팅하듯 모르는 내용을 자유롭게 남긴다. 보고 있는 챕터(와 고른 문제)가 맥락으로 함께 저장되고,
 * AI 채점 프롬프트에 들어가 설명을 받으면 답글처럼 아래에 붙는다. (나만 봄)
 * @author seulgae
 * @version 1.0, 문제집 메모
 */
export default function MemoDrawer({ bookId, chapter, question, onClearQuestion, onClose, onChanged }) {
  const theme = useTheme()
  const mobile = useMediaQuery(theme.breakpoints.down('md'))
  const [memos, setMemos] = useState(null)
  const [text, setText] = useState('')
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  const listRef = useRef(null)

  const load = useCallback(
    () =>
      fetchBookMemos(bookId).then(
        (data) => setMemos(data),
        (e) => setError(e),
      ),
    [bookId],
  )

  useEffect(() => {
    load()
  }, [load])

  useEffect(() => {
    const list = listRef.current
    if (list) list.scrollTop = list.scrollHeight
  }, [memos])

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

  const send = () => {
    const content = text.trim()
    if (!content || busy) return
    run(async () => {
      await createBookMemo(bookId, { content, chapterSeq: chapter?.seq ?? null, questionId: question?.id ?? null })
      setText('')
      onClearQuestion()
      await load()
      onChanged()
    })
  }

  const remove = (memo) => {
    if (!window.confirm('이 메모를 삭제할까요?')) return
    run(async () => {
      await deleteBookMemo(memo.id)
      await load()
      onChanged()
    })
  }

  const onKeyDown = (event) => {
    // 한글 조합 중 Enter 는 글자 확정이므로 보내지 않는다
    if (event.key === 'Enter' && !event.shiftKey && !event.nativeEvent.isComposing && !mobile) {
      event.preventDefault()
      send()
    }
  }

  return (
    <Drawer
      open
      anchor={mobile ? 'bottom' : 'right'}
      onClose={onClose}
      slotProps={{
        paper: {
          sx: mobile
            ? { height: '85dvh', borderTopLeftRadius: 16, borderTopRightRadius: 16 }
            : { width: 420, maxWidth: '100vw' },
        },
      }}
    >
      <Stack sx={{ height: '100%' }}>
        <Stack direction="row" sx={{ alignItems: 'center', px: 2, pt: 1.5, pb: 1 }}>
          <Box sx={{ flex: 1 }}>
            <Typography variant="h6" component="h2" sx={{ fontWeight: 800 }}>
              메모
            </Typography>
            <Typography variant="caption" color="text.secondary">
              모르는 용어·궁금한 점을 편하게 적어 두면, AI 채점 때 한꺼번에 설명받아요.
            </Typography>
          </Box>
          <IconButton aria-label="닫기" onClick={onClose}>
            <CloseRounded />
          </IconButton>
        </Stack>

        <Box ref={listRef} sx={{ flex: 1, overflowY: 'auto', px: 2, py: 1.5, borderTop: 1, borderBottom: 1, borderColor: 'divider' }}>
          {!memos && !error && <CircularProgress size={24} sx={{ display: 'block', mx: 'auto', mt: 4 }} />}
          {memos && memos.length === 0 && (
            <Typography variant="body2" color="text.secondary" sx={{ textAlign: 'center', mt: 4 }}>
              아직 메모가 없어요.
              <br />
              예: &quot;1차 캐시가 뭔지 모르겠음&quot;, &quot;flush 랑 commit 차이?&quot;
            </Typography>
          )}
          {memos && (
            <Stack spacing={2}>
              {memos.map((memo) => (
                <MemoBubble key={memo.id} memo={memo} onDelete={remove} busy={busy} />
              ))}
            </Stack>
          )}
        </Box>

        <Stack spacing={1} sx={{ p: 1.5, pb: 'calc(12px + env(safe-area-inset-bottom))' }}>
          {error && (
            <Alert severity="error" onClose={() => setError(null)}>
              {error.message}
            </Alert>
          )}
          <Stack direction="row" spacing={0.75} sx={{ flexWrap: 'wrap', rowGap: 0.5 }}>
            {chapter && <Chip size="small" label={chapter.title} variant="outlined" />}
            {question && <Chip size="small" color="primary" label={`Q${question.seq}에 메모`} onDelete={onClearQuestion} />}
          </Stack>
          <Stack direction="row" spacing={1} sx={{ alignItems: 'flex-end' }}>
            <TextField
              fullWidth
              multiline
              maxRows={5}
              size="small"
              placeholder="모르는 내용을 적어 보세요"
              value={text}
              onChange={(event) => setText(event.target.value.slice(0, MAX_LENGTH))}
              onKeyDown={onKeyDown}
              disabled={busy}
              autoFocus={!mobile}
            />
            <IconButton color="primary" aria-label="메모 보내기" onClick={send} disabled={busy || !text.trim()}>
              <SendRounded />
            </IconButton>
          </Stack>
        </Stack>
      </Stack>
    </Drawer>
  )
}
