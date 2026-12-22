import { useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Checkbox from '@mui/material/Checkbox'
import FormControlLabel from '@mui/material/FormControlLabel'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import FormDialog from '../../components/common/FormDialog.jsx'
import { buildBulkJobPrompt, parseBulkJobDraft } from './jobAiDraft.js'

const FIELD_LABELS = {
  positionTitle: '포지션',
  channel: '지원 경로',
  deadlineDate: '공고 마감일',
  memo: 'AI 공고 메모',
}

/** 전체 지원 내역에서 수정할 공고를 골라 AI 답변을 확인하고 저장한다. */
export default function JobBulkAiDialog({ jobs, onClose, onSave }) {
  const [selectedIds, setSelectedIds] = useState(() => new Set())
  const [answer, setAnswer] = useState('')
  const [updates, setUpdates] = useState(null)
  const [message, setMessage] = useState(null)
  const selected = jobs.filter((job) => selectedIds.has(job.id))
  const selectedById = new Map(selected.map((job) => [job.id, job]))
  const allSelected = jobs.length > 0 && selected.length === jobs.length

  const changeSelection = (ids) => {
    setSelectedIds(ids)
    setUpdates(null)
    setMessage(null)
  }

  const toggleJob = (id, checked) => {
    const next = new Set(selectedIds)
    if (checked) next.add(id)
    else next.delete(id)
    changeSelection(next)
  }

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(buildBulkJobPrompt(selected))
      setMessage({ severity: 'success', text: '프롬프트를 복사했어요. 사용하는 AI에 붙여넣어 주세요.' })
    } catch {
      setMessage({ severity: 'error', text: '프롬프트를 복사하지 못했어요. 브라우저의 클립보드 접근을 확인해 주세요.' })
    }
  }

  const preview = () => {
    try {
      setUpdates(parseBulkJobDraft(answer, selected))
      setMessage(null)
    } catch (error) {
      setMessage({ severity: 'error', text: error.message })
    }
  }

  const changePreview = () => {
    setUpdates(null)
    setMessage(null)
  }

  return (
    <FormDialog
      title="기존 공고 일괄 수정"
      onClose={onClose}
      onSubmit={() => onSave(updates)}
      submitLabel={updates ? `${updates.length}건 반영` : '변경 내용 반영'}
      submitDisabled={!updates || updates.some(({ id }) => !selectedById.has(id))}
    >
      {updates ? (
        <>
          <Alert severity="info">
            선택한 {selected.length}건 중 AI가 답변한 {updates.length}건을 수정해요.
            기존 메모에 AI 공고 정리를 추가하고, 이후에는 그 정리만 갱신해요.
          </Alert>
          {updates.map(({ id, ...fields }) => (
            <Paper key={id} variant="outlined" sx={{ p: 1.5, overflowWrap: 'anywhere' }}>
              <Typography fontWeight={700}>
                {selectedById.get(id)?.companyName ?? '목록에서 사라진 공고'} · {id}
              </Typography>
              {Object.entries(fields).map(([field, value]) => (
                <Box key={field} sx={{ mt: 1 }}>
                  <Typography variant="caption" color="text.secondary">{FIELD_LABELS[field]}</Typography>
                  <Typography variant="body2" sx={{ whiteSpace: 'pre-wrap' }}>{value}</Typography>
                </Box>
              ))}
            </Paper>
          ))}
          <Button onClick={changePreview} sx={{ alignSelf: 'flex-start' }}>선택 및 답변 수정</Button>
        </>
      ) : (
        <>
          <Stack spacing={1}>
            <Stack direction="row" spacing={1} sx={{ alignItems: 'center', justifyContent: 'space-between' }}>
              <FormControlLabel
                label="전체 선택"
                control={
                  <Checkbox
                    checked={allSelected}
                    indeterminate={!allSelected && selected.length > 0}
                    disabled={!jobs.length}
                    onChange={(_, checked) => changeSelection(new Set(checked ? jobs.map((job) => job.id) : []))}
                  />
                }
              />
              <Typography variant="body2" color="text.secondary" aria-live="polite">
                {selected.length} / {jobs.length}건 선택
              </Typography>
            </Stack>
            <Paper variant="outlined" role="group" aria-label="등록된 공고" sx={{ maxHeight: 240, overflowY: 'auto', px: 1.25 }}>
              {jobs.map((job) => (
                <FormControlLabel
                  key={job.id}
                  control={<Checkbox checked={selectedIds.has(job.id)} onChange={(_, checked) => toggleJob(job.id, checked)} />}
                  label={
                    <Box sx={{ py: 0.75, overflowWrap: 'anywhere' }}>
                      <Typography variant="body2" fontWeight={700}>{job.companyName}</Typography>
                      <Typography variant="caption" color="text.secondary">
                        {[job.positionTitle, job.appliedDate, job.postingUrl ? null : '공고 주소 없음'].filter(Boolean).join(' · ')}
                      </Typography>
                    </Box>
                  }
                  sx={{ display: 'flex', mx: 0 }}
                />
              ))}
            </Paper>
          </Stack>
          <Typography variant="body2" color="text.secondary">
            선택한 공고의 프롬프트를 AI에 붙여넣으세요. 주소가 없거나 만료된 공고는 원문을 함께 붙일 수 있어요.
          </Typography>
          <Button variant="outlined" onClick={copy} disabled={!selected.length} sx={{ alignSelf: 'flex-start' }}>
            프롬프트 복사
          </Button>
          <TextField
            label="AI 답변"
            multiline
            minRows={4}
            maxRows={12}
            value={answer}
            onChange={(event) => {
              setAnswer(event.target.value)
              setMessage(null)
            }}
          />
          {message && <Alert severity={message.severity}>{message.text}</Alert>}
          <Button variant="outlined" disabled={!selected.length || !answer.trim()} onClick={preview} sx={{ alignSelf: 'flex-end' }}>
            변경 내용 미리보기
          </Button>
        </>
      )}
    </FormDialog>
  )
}
