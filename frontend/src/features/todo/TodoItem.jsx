import Box from '@mui/material/Box'
import ButtonBase from '@mui/material/ButtonBase'
import Checkbox from '@mui/material/Checkbox'
import Chip from '@mui/material/Chip'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { tokens } from '../../app/theme.js'
import { dDay } from '../../utils/date.js'
import { PRIORITY } from './todoMeta.js'

/**
 * 일반 목록에서는 완료 체크박스를 오른쪽에, 선택 삭제 모드에서는 대상 체크박스를 왼쪽에 표시한다.
 * @author seulgae
 * @version 1.0, 완료와 삭제 대상 체크박스의 위치 구분
 * @see TodoDetailDialog
 */
export default function TodoItem({ todo, onToggle, onOpen, onSelect, selected, selectingDisabled, divider = true }) {
  const due = todo.completed ? null : dDay(todo.dueDate)
  const priority = PRIORITY[todo.priority]
  const checkbox = (
    <Checkbox
      checked={onSelect ? selected : todo.completed}
      disabled={onSelect && selectingDisabled}
      onChange={onSelect ?? ((event) => onToggle(todo, event.target.checked))}
      slotProps={{ input: { 'aria-label': `${todo.title} ${onSelect ? '삭제 대상 선택' : '완료'}` } }}
      sx={{ flexShrink: 0, p: 1, '& .MuiSvgIcon-root': { fontSize: 32 } }}
    />
  )

  return (
    <Box
      sx={{
        display: 'flex',
        alignItems: 'center',
        gap: 1,
        py: 1,
        pl: 0.5,
        borderBottom: divider ? `1px solid ${tokens.line}` : 'none',
        '&:last-of-type': { borderBottom: 'none' },
      }}
    >
      {onSelect && checkbox}
      <ButtonBase
        onClick={onSelect ?? onOpen}
        disabled={onSelect ? selectingDisabled : !onOpen}
        sx={{ flex: 1, minWidth: 0, display: 'block', textAlign: 'left', borderRadius: 1, py: 0.5 }}
      >
        <Typography
          sx={{
            fontWeight: 600,
            color: todo.completed ? 'text.secondary' : 'text.primary',
            textDecoration: todo.completed ? 'line-through' : 'none',
            overflow: 'hidden',
            textOverflow: 'ellipsis',
            whiteSpace: 'nowrap',
          }}
        >
          {todo.title}
        </Typography>
        {(due || todo.priority === 'HIGH' || todo.memo) && (
          <Stack direction="row" spacing={0.75} sx={{ mt: 0.5, alignItems: 'center', minWidth: 0 }}>
            {due && <Chip size="small" label={due.label} color={due.color} variant="outlined" />}
            {todo.priority === 'HIGH' && !todo.completed && (
              <Chip size="small" label={priority.label} color={priority.color} />
            )}
            {todo.memo && (
              <Typography
                variant="caption"
                color="text.secondary"
                sx={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}
              >
                {todo.memo}
              </Typography>
            )}
          </Stack>
        )}
      </ButtonBase>
      {!onSelect && checkbox}
    </Box>
  )
}
