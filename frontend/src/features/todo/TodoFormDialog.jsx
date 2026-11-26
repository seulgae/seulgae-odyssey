import { useState } from 'react'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import ToggleButton from '@mui/material/ToggleButton'
import ToggleButtonGroup from '@mui/material/ToggleButtonGroup'
import Typography from '@mui/material/Typography'
import FormDialog from '../../components/common/FormDialog.jsx'
import { PRIORITY } from './todoMeta.js'

/** todo 가 있으면 수정, 없으면 등록 */
export default function TodoFormDialog({ todo, onClose, onSave, onDelete }) {
  const [form, setForm] = useState({
    title: todo?.title ?? '',
    dueDate: todo?.dueDate ?? '',
    priority: todo?.priority ?? 'MEDIUM',
    memo: todo?.memo ?? '',
  })
  const change = (field) => (event) => setForm((prev) => ({ ...prev, [field]: event.target.value }))

  return (
    <FormDialog
      title={todo ? '할 일 수정' : '할 일 추가'}
      onClose={onClose}
      onSubmit={() =>
        onSave({ ...form, title: form.title.trim(), dueDate: form.dueDate || null, memo: form.memo || null })
      }
      onDelete={todo ? onDelete : undefined}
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
