import { useId, useState } from 'react'
import AutoAwesomeRounded from '@mui/icons-material/AutoAwesomeRounded'
import EditOutlined from '@mui/icons-material/EditOutlined'
import PauseCircleOutlineRounded from '@mui/icons-material/PauseCircleOutlineRounded'
import PlayCircleOutlineRounded from '@mui/icons-material/PlayCircleOutlineRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { holdTodo, saveCompletionNote } from '../../api/odyssey.js'
import { tokens } from '../../app/theme.js'
import { formatDate, formatDoneAt } from '../../utils/date.js'
import { PRIORITY } from './todoMeta.js'

function statusLabel(todo) {
  if (todo.completed) return todo.completedAt ? `완료 (${formatDoneAt(todo.completedAt)})` : '완료'
  if (todo.held) return todo.heldAt ? `보류 (${formatDoneAt(todo.heldAt)}부터)` : '보류'
  return '진행 중'
}

/**
 * 선택한 할 일의 제목, 상태, 마감일, 중요도, 메모를 보여 준다.
 * - 진행 중: 사유를 적고 보류 / 보류 중: 사유 확인·보류 해제
 * - 완료: 완료 내용 기록, AI 피드백 확인
 * @author seulgae
 * @version 1.1, 보류·완료 내용·AI 피드백
 * @see TodoFormDialog
 */
export default function TodoDetailDialog({ todo, onClose, onEdit, onDelete, onChanged, deleting, deleteError }) {
  const titleId = useId()
  const priority = PRIORITY[todo.priority]
  const [holding, setHolding] = useState(false)
  const [reason, setReason] = useState('')
  const [note, setNote] = useState(todo.completionNote ?? '')
  const [noteSaved, setNoteSaved] = useState(false)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  const locked = busy || deleting

  const run = async (action) => {
    setBusy(true)
    setError(null)
    try {
      await action()
    } catch (e) {
      setError(e.message)
    } finally {
      setBusy(false)
    }
  }

  const hold = () =>
    run(async () => {
      await holdTodo(todo.id, true, reason.trim())
      setHolding(false)
      setReason('')
      onChanged()
    })

  const release = () =>
    run(async () => {
      await holdTodo(todo.id, false)
      onChanged()
    })

  const saveNote = () =>
    run(async () => {
      await saveCompletionNote(todo.id, note)
      setNoteSaved(true)
      onChanged()
    })

  return (
    <Dialog open onClose={locked ? undefined : onClose} aria-labelledby={titleId} fullWidth maxWidth="sm">
      <DialogTitle id={titleId}>할 일 상세</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2}>
          {(deleteError || error) && <Alert severity="error">{deleteError || error}</Alert>}
          <Typography component="h3" variant="h6" sx={{ overflowWrap: 'anywhere' }}>
            {todo.title}
          </Typography>
          <Box component="dl" sx={{
            m: 0,
            display: 'grid',
            gridTemplateColumns: 'max-content minmax(0, 1fr)',
            columnGap: 2,
            rowGap: 1.5,
            alignItems: 'baseline',
            '& dd': { m: 0 },
          }}>
            <Typography component="dt" variant="body2" color="text.secondary">상태</Typography>
            <Typography component="dd" variant="body2">{statusLabel(todo)}</Typography>
            {todo.held && !todo.completed && (
              <>
                <Typography component="dt" variant="body2" color="text.secondary">보류 사유</Typography>
                <Typography component="dd" variant="body2" sx={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>
                  {todo.holdReason}
                </Typography>
              </>
            )}
            <Typography component="dt" variant="body2" color="text.secondary">마감일</Typography>
            <Typography component="dd" variant="body2">
              {todo.dueDate ? (
                <time dateTime={todo.dueDate}>{todo.dueDate.slice(0, 4)}년 {formatDate(todo.dueDate)}</time>
              ) : '없음'}
            </Typography>
            <Typography component="dt" variant="body2" color="text.secondary">중요도</Typography>
            <Box component="dd"><Chip size="small" label={priority.label} color={priority.color} /></Box>
            <Typography component="dt" variant="body2" color="text.secondary">메모</Typography>
            <Typography component="dd" variant="body2" sx={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>
              {todo.memo || '없음'}
            </Typography>
          </Box>

          {!todo.completed && !todo.held && !holding && (
            <Box>
              <Button size="small" variant="outlined" startIcon={<PauseCircleOutlineRounded />}
                onClick={() => setHolding(true)} disabled={locked}>
                보류하기
              </Button>
            </Box>
          )}
          {!todo.completed && !todo.held && holding && (
            <Stack spacing={1}>
              <TextField
                label="보류 사유"
                placeholder="예: 로그인 개편이랑 같이 해야 해서 보류"
                multiline
                minRows={2}
                value={reason}
                onChange={(event) => setReason(event.target.value.slice(0, 500))}
                disabled={locked}
                autoFocus
              />
              <Stack direction="row" spacing={1} sx={{ justifyContent: 'flex-end' }}>
                <Button size="small" color="inherit" onClick={() => setHolding(false)} disabled={locked}>취소</Button>
                <Button size="small" variant="contained" onClick={hold} disabled={locked || !reason.trim()}>보류</Button>
              </Stack>
            </Stack>
          )}
          {!todo.completed && todo.held && (
            <Box>
              <Button size="small" variant="outlined" startIcon={<PlayCircleOutlineRounded />} onClick={release} disabled={locked}>
                보류 해제
              </Button>
            </Box>
          )}

          {todo.completed && (
            <Stack spacing={1}>
              <TextField
                label="완료 내용"
                placeholder="무엇을 어떻게 했는지, 막혔던 점이나 배운 점을 적어 두면 AI 피드백에 쓰여요."
                multiline
                minRows={3}
                maxRows={10}
                value={note}
                onChange={(event) => {
                  setNote(event.target.value.slice(0, 2000))
                  setNoteSaved(false)
                }}
                disabled={locked}
              />
              <Stack direction="row" spacing={1} sx={{ justifyContent: 'flex-end', alignItems: 'center' }}>
                {noteSaved && <Typography variant="caption" color="primary">저장했어요</Typography>}
                <Button size="small" variant="contained" onClick={saveNote}
                  disabled={locked || note === (todo.completionNote ?? '')}>
                  완료 내용 저장
                </Button>
              </Stack>
            </Stack>
          )}

          {todo.aiFeedback && (
            <Stack direction="row" spacing={1} sx={{ alignItems: 'flex-start' }}>
              <AutoAwesomeRounded color="primary" sx={{ fontSize: 18, mt: 0.75 }} />
              <Box sx={{ px: 1.5, py: 1, borderRadius: 1.5, bgcolor: tokens.surfaceSoft, minWidth: 0 }}>
                <Typography variant="caption" color="primary" sx={{ fontWeight: 700 }}>AI 피드백</Typography>
                <Typography variant="body2" sx={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>
                  {todo.aiFeedback}
                </Typography>
              </Box>
            </Stack>
          )}
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onDelete} disabled={locked} color="error" sx={{ mr: 'auto' }}>삭제</Button>
        <Button onClick={onClose} disabled={locked} color="inherit">닫기</Button>
        <Button onClick={onEdit} disabled={locked} variant="contained" startIcon={<EditOutlined />}>수정</Button>
      </DialogActions>
    </Dialog>
  )
}
