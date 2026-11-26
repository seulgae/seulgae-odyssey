import Box from '@mui/material/Box'
import ButtonBase from '@mui/material/ButtonBase'
import Checkbox from '@mui/material/Checkbox'
import Chip from '@mui/material/Chip'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { tokens } from '../../app/theme.js'
import { dDay } from '../../utils/date.js'
import { PRIORITY } from './todoMeta.js'

/** 할 일 한 줄: 체크박스로 바로 완료 처리, 나머지 영역을 누르면 수정 팝업 */
export default function TodoItem({ todo, onToggle, onEdit, divider = true }) {
  const due = todo.completed ? null : dDay(todo.dueDate)
  const priority = PRIORITY[todo.priority]

  return (
    <Box
      sx={{
        display: 'flex',
        alignItems: 'flex-start',
        gap: 0.5,
        py: 1,
        borderBottom: divider ? `1px solid ${tokens.line}` : 'none',
        '&:last-of-type': { borderBottom: 'none' },
      }}
    >
      <Checkbox
        checked={todo.completed}
        onChange={(event) => onToggle(todo, event.target.checked)}
        slotProps={{ input: { 'aria-label': `${todo.title} 완료` } }}
        sx={{ mt: -0.5 }}
      />
      <ButtonBase
        onClick={() => onEdit?.(todo)}
        disabled={!onEdit}
        sx={{ flex: 1, minWidth: 0, display: 'block', textAlign: 'left', borderRadius: 1, py: 0.25 }}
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
    </Box>
  )
}
