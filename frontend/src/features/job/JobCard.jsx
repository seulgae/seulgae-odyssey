import OpenInNewRounded from '@mui/icons-material/OpenInNewRounded'
import Avatar from '@mui/material/Avatar'
import ButtonBase from '@mui/material/ButtonBase'
import Card from '@mui/material/Card'
import Chip from '@mui/material/Chip'
import IconButton from '@mui/material/IconButton'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { alpha } from '@mui/material/styles'
import { tokens } from '../../app/theme.js'
import { dDay, formatDate, todayString } from '../../utils/date.js'
import { JOB_TIME_ZONE } from './jobMeta.js'
import JobStatusChip from './JobStatusChip.jsx'

/** 지원 내역 카드: 회사·포지션·단계(바로 변경)·일정 */
export default function JobCard({ job, onEdit, onStatusChange, statusBusy }) {
  const deadline = job.status === 'INTERESTED' ? dDay(job.deadlineDate) : null
  const resumeViewed = job.resumeViewedDate ? dDay(job.resumeViewedDate, todayString(JOB_TIME_ZONE)) : null

  return (
    <Card sx={{ p: 2 }}>
      <Stack direction="row" spacing={1.5} sx={{ alignItems: 'flex-start' }}>
        <Avatar
          variant="rounded"
          sx={{ bgcolor: alpha(tokens.accent, 0.1), color: 'primary.main', fontWeight: 800, borderRadius: 2.5 }}
        >
          {job.companyName.slice(0, 1)}
        </Avatar>
        <ButtonBase
          onClick={() => onEdit(job)}
          disabled={statusBusy}
          aria-label={`${job.companyName} 지원 내역 수정`}
          sx={{ flex: 1, minWidth: 0, display: 'block', textAlign: 'left', borderRadius: 1 }}
        >
          <Typography variant="subtitle1" sx={{ fontWeight: 700 }} noWrap>
            {job.companyName}
          </Typography>
          {(job.positionTitle || job.channel) && (
            <Typography variant="body2" color="text.secondary" noWrap>
              {[job.positionTitle, job.channel].filter(Boolean).join(' · ')}
            </Typography>
          )}
        </ButtonBase>
        {job.postingUrl && (
          <IconButton
            size="small"
            component="a"
            href={job.postingUrl}
            target="_blank"
            rel="noopener noreferrer"
            aria-label="공고 열기"
          >
            <OpenInNewRounded fontSize="small" />
          </IconButton>
        )}
      </Stack>
      <Stack direction="row" spacing={1} sx={{ mt: 1.5, alignItems: 'center', flexWrap: 'wrap', rowGap: 1 }}>
        <JobStatusChip status={job.status} disabled={statusBusy} onChange={(status) => onStatusChange(job, status)} />
        {job.deadlineDate && (
          <Chip size="small" variant="outlined" color={deadline?.color}
            label={`마감 ${formatDate(job.deadlineDate)}${deadline ? ` · ${deadline.label}` : ''}`} />
        )}
        {job.appliedDate && (
          <Typography variant="caption" color="text.secondary" sx={{ ml: 'auto !important' }}>
            {formatDate(job.appliedDate)} 지원
          </Typography>
        )}
      </Stack>
      {resumeViewed && (
        <Chip
          size="small"
          variant="outlined"
          label={`이력서 열람 ${formatDate(job.resumeViewedDate)} · ${resumeViewed.label}`}
          sx={{ mt: 1.25 }}
        />
      )}
      {job.memo && (
        <Typography variant="body2" color="text.secondary" sx={{ mt: 1.5, whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>
          {job.memo}
        </Typography>
      )}
    </Card>
  )
}
