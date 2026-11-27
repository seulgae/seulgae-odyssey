import { useId } from 'react'
import EditOutlined from '@mui/icons-material/EditOutlined'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { formatDate } from '../../utils/date.js'
import { PRIORITY } from './todoMeta.js'

/**
 * 선택한 할 일의 제목, 상태, 마감일, 중요도, 메모를 읽기 전용으로 표시한다.
 * @author seulgae
 * @version 1.0, 상세에서 수정 화면으로 전환
 * @see TodoFormDialog
 */
export default function TodoDetailDialog({ todo, onClose, onEdit }) {
  const titleId = useId()
  const priority = PRIORITY[todo.priority]

  return (
    <Dialog open onClose={onClose} aria-labelledby={titleId} fullWidth maxWidth="sm">
      <DialogTitle id={titleId}>할 일 상세</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2}>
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
            <Typography component="dd" variant="body2">{todo.completed ? '완료' : '진행 중'}</Typography>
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
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} color="inherit">닫기</Button>
        <Button onClick={onEdit} variant="contained" startIcon={<EditOutlined />}>수정</Button>
      </DialogActions>
    </Dialog>
  )
}
