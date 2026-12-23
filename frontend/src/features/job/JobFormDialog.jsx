import { useEffect, useRef, useState } from 'react'
import EventBusyOutlined from '@mui/icons-material/EventBusyOutlined'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Checkbox from '@mui/material/Checkbox'
import FormControlLabel from '@mui/material/FormControlLabel'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import { fetchJobPostingMemo } from '../../api/odyssey.js'
import FormDialog from '../../components/common/FormDialog.jsx'
import { todayString } from '../../utils/date.js'
import JobAiDraftPanel from './JobAiDraftPanel.jsx'
import { applyJobDraft } from './jobAiDraft.js'
import { JOB_STATUS, JOB_STATUS_KEYS, JOB_TIME_ZONE } from './jobMeta.js'

const MEMO_LIMIT = 2000

/** 등록하거나 수정할 지원 내역을 입력받는다. */
export default function JobFormDialog({ job, onClose, onSave, onDelete, onBulkAi, openAi = false }) {
  const [form, setForm] = useState({
    companyName: job?.companyName ?? '',
    positionTitle: job?.positionTitle ?? '',
    status: job?.status ?? 'INTERESTED',
    channel: job?.channel ?? '',
    postingUrl: job?.postingUrl ?? '',
    appliedDate: job?.appliedDate ?? '',
    deadlineDate: job?.deadlineDate ?? '',
    resumeViewed: Boolean(job?.resumeViewedDate),
    resumeViewedDate: job?.resumeViewedDate ?? '',
    memo: job?.memo ?? '',
    noMemoSpace: false,
    aiMemo: '',
  })
  const [lookup, setLookup] = useState({ busy: false, error: '', success: false })
  const [aiApplied, setAiApplied] = useState(false)
  const postingRequest = useRef(null)
  const attemptedUrl = useRef(job?.postingUrl?.trim() ?? '')
  const change = (field) => (event) => setForm((prev) => ({ ...prev, [field]: event.target.value }))
  const blankToNull = (value) => (value.trim() === '' ? null : value.trim())
  const today = todayString(JOB_TIME_ZONE)
  const invalidResumeDate = form.resumeViewed && (!form.resumeViewedDate || form.resumeViewedDate > today)

  useEffect(() => () => postingRequest.current?.abort(), [])

  const changePostingUrl = (event) => {
    postingRequest.current?.abort()
    postingRequest.current = null
    setLookup({ busy: false, error: '', success: false })
    const postingUrl = event.target.value
    setForm((prev) => ({ ...prev, postingUrl, noMemoSpace: false }))
  }

  /** 입력한 공고 주소에서 메모를 생성하고 기존 메모 뒤에 붙인다. */
  const importPostingMemo = async ({ retry = false } = {}) => {
    const url = form.postingUrl.trim()
    if (!url || postingRequest.current || (!retry && url === attemptedUrl.current)) return
    attemptedUrl.current = url
    const controller = new AbortController()
    postingRequest.current = controller
    setLookup({ busy: true, error: '', success: false })
    try {
      const { memo } = await fetchJobPostingMemo(url, controller.signal)
      if (controller.signal.aborted) return
      setForm((prev) => {
        if (prev.postingUrl.trim() !== url || prev.memo.includes(memo)) return prev
        const combined = [prev.memo.trimEnd(), memo].filter(Boolean).join('\n\n')
        return combined.length <= MEMO_LIMIT
          ? { ...prev, memo: combined, noMemoSpace: false }
          : { ...prev, noMemoSpace: true }
      })
      setLookup({ busy: false, error: '', success: true, postingText: memo })
    } catch (error) {
      if (!controller.signal.aborted) setLookup({ busy: false, error: error.message, success: false })
    } finally {
      if (postingRequest.current === controller) postingRequest.current = null
    }
  }

  const submit = () =>
    onSave({
      companyName: form.companyName.trim(),
      positionTitle: blankToNull(form.positionTitle),
      status: form.status,
      channel: blankToNull(form.channel),
      postingUrl: blankToNull(form.postingUrl),
      appliedDate: form.appliedDate || null,
      deadlineDate: form.deadlineDate || null,
      ...(job && {
        resumeViewed: form.resumeViewed,
        resumeViewedDate: form.resumeViewed ? form.resumeViewedDate : null,
      }),
      memo: blankToNull(form.memo),
    })

  const aiSection = (
    <>
      <JobAiDraftPanel
        initiallyExpanded={openAi}
        postingUrl={form.postingUrl}
        postingText={lookup.postingText}
        loading={lookup.busy}
        onApply={(draft) => {
          setForm(applyJobDraft(form, draft, lookup.postingText))
          setAiApplied(true)
        }}
      />
      {aiApplied && <Alert severity="success">AI가 정리한 내용을 입력란에 반영했어요. 확인한 뒤 저장해 주세요.</Alert>}
    </>
  )

  return (
    <FormDialog
      title={job ? '지원 내역 수정' : '지원 내역 추가'}
      onClose={onClose}
      onSubmit={submit}
      onDelete={job ? onDelete : undefined}
      submitDisabled={lookup.busy || invalidResumeDate}
      deleteMessage={job ? `'${job.companyName}' 지원 내역을 삭제할까요? 되돌릴 수 없습니다.` : undefined}
    >
      {openAi && onBulkAi && (
        <Button variant="outlined" onClick={onBulkAi} sx={{ alignSelf: 'flex-start' }}>
          기존 공고 일괄 수정
        </Button>
      )}
      {openAi && aiSection}
      <TextField label="회사 이름" value={form.companyName} onChange={change('companyName')} required autoFocus={!openAi} />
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
        {job && (
          <Button
            variant={form.status === 'INTERVIEW_NO_SHOW' ? 'contained' : 'outlined'}
            color="error"
            startIcon={<EventBusyOutlined />}
            aria-pressed={form.status === 'INTERVIEW_NO_SHOW'}
            onClick={() => setForm((prev) => ({ ...prev, status: 'INTERVIEW_NO_SHOW' }))}
            sx={{ flexShrink: 0, minHeight: 44, whiteSpace: 'nowrap' }}
          >
            면접 불참
          </Button>
        )}
      </Stack>
      <Stack spacing={1}>
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1} sx={{ alignItems: { sm: 'flex-start' } }}>
          <TextField
            label="공고 주소"
            placeholder="https://"
            type="url"
            fullWidth
            value={form.postingUrl}
            onChange={changePostingUrl}
            onBlur={() => importPostingMemo()}
            helperText="잡코리아·사람인 공고 상세 주소를 입력하면 메모를 가져와요."
          />
          <Button
            disabled={!form.postingUrl.trim() || lookup.busy}
            onClick={() => importPostingMemo({ retry: true })}
            sx={{ flexShrink: 0, minHeight: 44 }}
          >
            {lookup.busy ? '가져오는 중…' : '공고 메모 가져오기'}
          </Button>
        </Stack>
        {lookup.error && <Alert severity="info">{lookup.error}</Alert>}
        {form.noMemoSpace && <Alert severity="info">기존 메모와 공고 내용을 합하면 2,000자를 넘어요. 메모를 줄인 뒤 다시 가져올 수 있어요.</Alert>}
        {lookup.success && !form.noMemoSpace && <Alert severity="success">공고 메모를 가져왔어요. 내용을 확인하고 저장해 주세요.</Alert>}
      </Stack>
      {!openAi && aiSection}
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
      {job && (
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5} sx={{ alignItems: { sm: 'flex-start' } }}>
          <FormControlLabel
            label="이력서 열람"
            control={
              <Checkbox
                checked={form.resumeViewed}
                onChange={(_, checked) => setForm((prev) => ({
                  ...prev,
                  resumeViewed: checked,
                  resumeViewedDate: checked && !prev.resumeViewedDate ? today : prev.resumeViewedDate,
                }))}
              />
            }
          />
          {form.resumeViewed && (
            <TextField
              label="열람일"
              type="date"
              value={form.resumeViewedDate}
              onChange={change('resumeViewedDate')}
              required
              error={invalidResumeDate}
              helperText={invalidResumeDate ? '오늘 또는 이전 날짜를 선택해 주세요.' : undefined}
              slotProps={{ inputLabel: { shrink: true }, htmlInput: { max: today } }}
            />
          )}
        </Stack>
      )}
      <TextField label="메모" placeholder="면접 일정, 준비할 것 등" value={form.memo} onChange={change('memo')} multiline minRows={3} />
    </FormDialog>
  )
}
