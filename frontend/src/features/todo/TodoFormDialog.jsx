import { useState } from 'react'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import ToggleButton from '@mui/material/ToggleButton'
import ToggleButtonGroup from '@mui/material/ToggleButtonGroup'
import Typography from '@mui/material/Typography'
import FormDialog from '../../components/common/FormDialog.jsx'
import { PRIORITY } from './todoMeta.js'

/**
 * 할 일을 등록하거나 수정하는 양식.
 * @author seulgae
 * @version 1.0, 등록할 때 화면별 기본 마감일을 적용
 * @see TodoDetailDialog
 */
export default function TodoFormDialog({ todo, onClose, onSave, defaultDueDate = '' }) {
  const [form, setForm] = useState({
    title: todo?.title ?? '',
    dueDate: todo ? todo.dueDate ?? '' : defaultDueDate,
    priority: todo?.priority ?? 'MEDIUM',
    memo: todo?.memo ?? '',
  })
  /**
   * 지정한 입력 필드의 값을 갱신할 이벤트 핸들러를 반환한다.
   * @param {string} field 수정할 필드 이름
   * @returns {Function} 입력값을 저장하는 핸들러
   */
  const change = (field) => (event) => setForm((prev) => ({ ...prev, [field]: event.target.value }))

  return (
    <FormDialog
      title={todo ? '할 일 수정' : '할 일 추가'}
      onClose={onClose}
      onSubmit={() =>
        onSave({ ...form, title: form.title.trim(), dueDate: form.dueDate || null, memo: form.memo || null })
      }
      chatGptTarget={todo ? undefined : 'TODO'}
    >
      <TextField label="할 일" value={form.title} onChange={change('title')} required autoFocus />
      <TextField
        label="마감일"
        type="date"
        value={form.dueDate}
        onChange={change('dueDate')}
        slotProps={{ inputLabel: { shrink: true } }}
      />
      <Stack spacing={0.75}>
        <Typography variant="caption" color="text.secondary">
          중요도
        </Typography>
        <ToggleButtonGroup
          exclusive
          fullWidth
          size="small"
          color="primary"
          value={form.priority}
          onChange={(_, value) => value && setForm((prev) => ({ ...prev, priority: value }))}
        >
          {Object.entries(PRIORITY).map(([value, meta]) => (
            <ToggleButton key={value} value={value}>
              {meta.label}
            </ToggleButton>
          ))}
        </ToggleButtonGroup>
      </Stack>
      <TextField label="메모" value={form.memo} onChange={change('memo')} multiline minRows={3} />
    </FormDialog>
  )
}
