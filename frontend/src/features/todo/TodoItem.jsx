import Box from '@mui/material/Box'
import ButtonBase from '@mui/material/ButtonBase'
import Checkbox from '@mui/material/Checkbox'
import Chip from '@mui/material/Chip'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { tokens } from '../../app/theme.js'
import { dDay, formatDoneAt } from '../../utils/date.js'
import { PRIORITY } from './todoMeta.js'

/**
 * 일반 목록에서는 완료 체크박스를 오른쪽에, 선택 삭제 모드에서는 대상 체크박스를 왼쪽에 표시한다.
 * @author seulgae
 * @version 1.2, 보류 표시·사유
 * @see TodoDetailDialog
 */
export default function TodoItem({ todo, onToggle, onOpen, onSelect, selected, selectingDisabled, divider = true, detailed = false }) {
  const due = todo.completed ? null : dDay(todo.dueDate)
  const priority = PRIORITY[todo.priority]
  const showPriority = todo.priority === 'HIGH' && !todo.completed
  const heldNow = todo.held && !todo.completed
  const doneAt = todo.completed && todo.completedAt ? formatDoneAt(todo.completedAt) : null
  const checkbox = (
    <Checkbox
      checked={onSelect ? selected : todo.completed}
      disabled={onSelect && selectingDisabled}
      onChange={onSelect ?? ((event) => onToggle(todo, event.target.checked))}
      slotProps={{ input: { 'aria-label': `${todo.title} ${onSelect ? '삭제 대상 선택' : '완료'}` } }}
      sx={{ flexShrink: 0, p: 1, ...(detailed && { minWidth: 44, minHeight: 44 }),
        '& .MuiSvgIcon-root': { fontSize: detailed ? 26 : 32 } }}
    />
  )

  return (
    <Box
      sx={{
        display: 'flex',
        alignItems: 'center',
        gap: 1,
        py: detailed ? 1.25 : 1,
        px: detailed ? { xs: 0.75, sm: 1.5 } : 0,
        pl: detailed ? { xs: 0.75, sm: 1.5 } : 0.5,
        ...(detailed && { borderRadius: selected ? 1 : 0, bgcolor: selected ? tokens.dangerSoft : undefined }),
        borderBottom: divider ? `1px solid ${tokens.line}` : 'none',
        '&:last-of-type': { borderBottom: 'none' },
      }}
    >
      {onSelect && checkbox}
      <ButtonBase
        onClick={onSelect ?? onOpen}
        disabled={onSelect ? selectingDisabled : !onOpen}
        sx={{
          flex: 1, minWidth: 0, display: 'block', textAlign: 'left', borderRadius: 1, py: 0.5,
          ...(detailed && { px: 0.5, '&:hover, &.Mui-focusVisible': { bgcolor: tokens.accentSoft } }),
        }}
      >
        <Typography
          sx={{
            fontWeight: detailed ? 700 : 600,
            color: todo.completed ? 'text.secondary' : 'text.primary',
            textDecoration: todo.completed ? 'line-through' : 'none',
            overflow: 'hidden',
            ...(detailed
              ? { display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical', overflowWrap: 'anywhere', lineHeight: 1.4 }
              : { textOverflow: 'ellipsis', whiteSpace: 'nowrap' }),
          }}
        >
          {todo.title}
        </Typography>
        {detailed && todo.memo && (
          <Typography variant="body2" color="text.secondary" noWrap sx={{ mt: 0.375 }}>
            {todo.memo}
          </Typography>
        )}
        {(due || doneAt || heldNow || showPriority || (!detailed && todo.memo)) && (
          <Stack direction="row" sx={{ mt: detailed ? 0.75 : 0.5, alignItems: 'center', minWidth: 0, gap: 0.75,
            flexWrap: detailed ? 'wrap' : 'nowrap' }}>
            {heldNow && <Chip size="small" label="보류" color="warning" />}
            {due && <Chip size="small" label={due.label} color={due.color} variant="outlined" />}
            {heldNow && todo.holdReason && (
              <Typography variant="caption" color="text.secondary"
                sx={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap', minWidth: 0 }}>
                {todo.holdReason}
              </Typography>
            )}
            {doneAt && (
              <Typography variant="caption" color="text.secondary" sx={{ flexShrink: 0 }}>
                {doneAt} 완료
              </Typography>
            )}
            {showPriority && (
              <Chip size="small" label={priority.label} color={priority.color} variant={detailed ? 'outlined' : 'filled'} />
            )}
            {!detailed && todo.memo && (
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
