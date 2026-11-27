import { useState } from 'react'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import FormDialog from '../../components/common/FormDialog.jsx'

const toNumber = (value) => (value === '' ? null : Number(value))

/** study 가 있으면 수정, 없으면 등록. 문제집 구독 항목(bookId)은 분량·진도·단위를 바꿀 수 없다. */
export default function StudyFormDialog({ study, onClose, onSave, onDelete }) {
  const linked = study?.bookId != null
  const [form, setForm] = useState({
    title: study?.title ?? '',
    category: study?.category ?? '',
    unit: study?.unit ?? '강',
    totalAmount: study?.totalAmount ?? '',
    currentAmount: study?.currentAmount ?? 0,
    startDate: study?.startDate ?? '',
    targetDate: study?.targetDate ?? '',
    memo: study?.memo ?? '',
  })
  const change = (field) => (event) => setForm((prev) => ({ ...prev, [field]: event.target.value }))

  const submit = () =>
    onSave({
      title: form.title.trim(),
      category: form.category.trim() || null,
      unit: form.unit.trim() || null,
      totalAmount: toNumber(form.totalAmount),
      currentAmount: toNumber(form.currentAmount) ?? 0,
      startDate: form.startDate || null,
      targetDate: form.targetDate || null,
      memo: form.memo || null,
    })

  return (
    <FormDialog
      title={study ? '학습 수정' : '학습 추가'}
      onClose={onClose}
      onSubmit={submit}
      onDelete={study ? onDelete : undefined}
      deleteMessage={linked ? '문제집 구독이 취소되고, 이 문제집에서 푼 기록이 모두 삭제됩니다. 계속할까요?' : undefined}
      chatGptTarget={study ? undefined : 'STUDY'}
    >
      <TextField label="학습 이름" placeholder="예) 토비의 스프링, 인프런 JPA 강의" value={form.title} onChange={change('title')} required autoFocus />
      <Stack direction="row" spacing={1.5}>
        <TextField label="분류" placeholder="책 / 강의 / 자격증" value={form.category} onChange={change('category')} />
        <TextField label="단위" placeholder="강, 페이지, 챕터" value={form.unit} onChange={change('unit')} disabled={linked} />
      </Stack>
      <Stack direction="row" spacing={1.5}>
        <TextField
          label="현재 진도"
          type="number"
          value={form.currentAmount}
          onChange={change('currentAmount')}
          disabled={linked}
          slotProps={{ htmlInput: { min: 0, inputMode: 'numeric' } }}
        />
        <TextField
          label="전체 분량"
          type="number"
          value={form.totalAmount}
          onChange={change('totalAmount')}
          required
          disabled={linked}
          helperText={linked ? '문제를 풀면 자동으로 바뀝니다' : undefined}
          slotProps={{ htmlInput: { min: 1, inputMode: 'numeric' } }}
        />
      </Stack>
      <Stack direction="row" spacing={1.5}>
        <TextField
          label="시작일"
          type="date"
          value={form.startDate}
          onChange={change('startDate')}
          slotProps={{ inputLabel: { shrink: true } }}
        />
        <TextField
          label="목표일"
          type="date"
          value={form.targetDate}
          onChange={change('targetDate')}
          slotProps={{ inputLabel: { shrink: true } }}
        />
      </Stack>
      <TextField label="메모" value={form.memo} onChange={change('memo')} multiline minRows={3} />
    </FormDialog>
  )
}
