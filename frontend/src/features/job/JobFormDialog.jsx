import { useState } from 'react'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import FormDialog from '../../components/common/FormDialog.jsx'
import { JOB_STATUS, JOB_STATUS_KEYS } from './jobMeta.js'

/** 등록하거나 수정할 지원 내역을 입력받는다. */
export default function JobFormDialog({ job, onClose, onSave, onDelete }) {
  const [form, setForm] = useState({
    companyName: job?.companyName ?? '',
    positionTitle: job?.positionTitle ?? '',
    status: job?.status ?? 'INTERESTED',
    channel: job?.channel ?? '',
    postingUrl: job?.postingUrl ?? '',
    appliedDate: job?.appliedDate ?? '',
    deadlineDate: job?.deadlineDate ?? '',
    memo: job?.memo ?? '',
  })
  const change = (field) => (event) => setForm((prev) => ({ ...prev, [field]: event.target.value }))
  const blankToNull = (value) => (value.trim() === '' ? null : value.trim())

  const submit = () =>
    onSave({
      companyName: form.companyName.trim(),
      positionTitle: blankToNull(form.positionTitle),
      status: form.status,
      channel: blankToNull(form.channel),
      postingUrl: blankToNull(form.postingUrl),
      appliedDate: form.appliedDate || null,
      deadlineDate: form.deadlineDate || null,
      memo: blankToNull(form.memo),
    })

  return (
    <FormDialog
      title={job ? '지원 내역 수정' : '지원 내역 추가'}
      onClose={onClose}
      onSubmit={submit}
      onDelete={job ? onDelete : undefined}
      deleteMessage={job ? `'${job.companyName}' 지원 내역을 삭제할까요? 되돌릴 수 없습니다.` : undefined}
    >
      <TextField label="회사 이름" value={form.companyName} onChange={change('companyName')} required autoFocus />
      <TextField label="포지션" placeholder="예) 백엔드 개발자" value={form.positionTitle} onChange={change('positionTitle')} />
      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
        <TextField select label="진행 단계" value={form.status} onChange={change('status')}>
          {JOB_STATUS_KEYS.map((key) => (
            <MenuItem key={key} value={key}>
              {JOB_STATUS[key].label}
            </MenuItem>
          ))}
        </TextField>
        <TextField label="지원 경로" placeholder="사람인, 원티드 등" value={form.channel} onChange={change('channel')} />
      </Stack>
      <TextField
        label="공고 주소"
        placeholder="https://"
        type="url"
        value={form.postingUrl}
        onChange={change('postingUrl')}
      />
      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
        <TextField
          label="지원일"
          type="date"
          value={form.appliedDate}
          onChange={change('appliedDate')}
          slotProps={{ inputLabel: { shrink: true } }}
          helperText="관심 이후 단계에서 비워 두면 오늘로 기록해요."
        />
        <TextField
          label="공고 마감일"
          type="date"
          value={form.deadlineDate}
          onChange={change('deadlineDate')}
          slotProps={{ inputLabel: { shrink: true } }}
        />
      </Stack>
      <TextField label="메모" placeholder="면접 일정, 준비할 것 등" value={form.memo} onChange={change('memo')} multiline minRows={3} />
    </FormDialog>
  )
}
