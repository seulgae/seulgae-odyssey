import ChevronRightRounded from '@mui/icons-material/ChevronRightRounded'
import Box from '@mui/material/Box'
import ButtonBase from '@mui/material/ButtonBase'
import Typography from '@mui/material/Typography'
import { formatDate } from '../../utils/date.js'
import JobStatusChip from './JobStatusChip.jsx'

/** 메모를 접어 두고 회사, 포지션, 진행 단계와 주요 날짜를 보여준다. */
export default function JobCard({ job, onOpen, onStatusChange, statusBusy }) {
  const showDeadline = job.status === 'INTERESTED' && job.deadlineDate
  const date = showDeadline ? job.deadlineDate : job.appliedDate

  return (
    <Box sx={{
      display: 'grid',
      gridTemplateColumns: { xs: 'minmax(0, 1fr) auto', md: 'minmax(0, 1fr) 9rem 8rem 8rem' },
      alignItems: 'center',
      columnGap: { xs: 1, md: 2 },
      rowGap: 0.75,
      borderTop: '1px solid',
      borderColor: 'divider',
      px: 2,
      py: 1.25,
    }}>
      <ButtonBase onClick={onOpen} aria-label={`${job.companyName} 지원 내역 상세`}
        sx={{ minWidth: 0, justifyContent: 'space-between', gap: 1, textAlign: 'left', borderRadius: 1, py: 0.5 }}>
        <Box sx={{ minWidth: 0 }}>
          <Typography variant="subtitle2" noWrap>{job.companyName}</Typography>
          {job.positionTitle && <Typography variant="body2" color="text.secondary" noWrap>{job.positionTitle}</Typography>}
        </Box>
        <ChevronRightRounded fontSize="small" color="action" />
      </ButtonBase>
      <Box sx={{ justifySelf: { xs: 'end', md: 'start' } }}>
        <JobStatusChip status={job.status} disabled={statusBusy} onChange={(status) => onStatusChange(job, status)} />
      </Box>
      <Typography variant="caption" color="text.secondary" sx={{ display: { xs: date ? 'block' : 'none', md: 'block' } }}>
        {date ? `${showDeadline ? '마감' : '지원'} ${formatDate(date)}` : '—'}
      </Typography>
      <Typography variant="caption" color="text.secondary"
        sx={{ gridColumn: { xs: 2, md: 'auto' }, display: { xs: job.resumeViewedDate ? 'block' : 'none', md: 'block' } }}>
        {job.resumeViewedDate ? `열람 ${formatDate(job.resumeViewedDate)}` : '—'}
      </Typography>
    </Box>
  )
}
