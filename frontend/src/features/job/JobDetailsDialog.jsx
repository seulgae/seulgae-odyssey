import CloseRounded from '@mui/icons-material/CloseRounded'
import OpenInNewRounded from '@mui/icons-material/OpenInNewRounded'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Divider from '@mui/material/Divider'
import IconButton from '@mui/material/IconButton'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { useTheme } from '@mui/material/styles'
import useMediaQuery from '@mui/material/useMediaQuery'
import { formatDate } from '../../utils/date.js'
import { JOB_STATUS } from './jobMeta.js'
import { postingSections, splitJobMemo } from './jobPosting.js'

const paragraphStyle = { whiteSpace: 'pre-wrap', overflowWrap: 'anywhere', lineHeight: 1.7 }

/** 수정 화면을 열지 않고 지원 날짜와 메모를 읽을 수 있다. */
export default function JobDetailsDialog({ job, onClose, onEdit }) {
  const theme = useTheme()
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'))
  const status = JOB_STATUS[job.status]
  const sections = splitJobMemo(job.memo)
  const dates = [
    ['지원일', job.appliedDate],
    ['이력서 열람일', job.resumeViewedDate],
    ['공고 마감일', job.deadlineDate],
  ]

  return (
    <Dialog open onClose={onClose} fullScreen={fullScreen} fullWidth maxWidth="md" aria-labelledby="job-details-title"
      slotProps={{ paper: { sx: { maxWidth: { sm: 680 } } } }}>
      <DialogTitle id="job-details-title" sx={{ display: 'flex', alignItems: 'flex-start', gap: 1 }}>
        <Box component="span" sx={{ flex: 1, overflowWrap: 'anywhere' }}>{job.companyName}</Box>
        <IconButton aria-label="닫기" onClick={onClose}><CloseRounded /></IconButton>
      </DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2.5}>
          <Stack spacing={1} sx={{ alignItems: 'flex-start' }}>
            {job.positionTitle && <Typography variant="subtitle1">{job.positionTitle}</Typography>}
            <Chip size="small" label={status.label} color={status.color} />
          </Stack>
          <Box component="dl" sx={{ display: 'grid', gridTemplateColumns: 'repeat(2, minmax(0, 1fr))', gap: 1.5, m: 0 }}>
            {dates.map(([label, value]) => (
              <Box key={label}>
                <Typography component="dt" variant="caption" color="text.secondary">{label}</Typography>
                <Typography component="dd" variant="body2" sx={{ m: 0 }}>{value ? formatDate(value) : '—'}</Typography>
              </Box>
            ))}
            {job.channel && (
              <Box>
                <Typography component="dt" variant="caption" color="text.secondary">지원 경로</Typography>
                <Typography component="dd" variant="body2" sx={{ m: 0 }}>{job.channel}</Typography>
              </Box>
            )}
          </Box>
          {sections.map(({ label, text }) => (
            <Box component="section" key={label} sx={{ borderTop: '1px solid', borderColor: 'divider', pt: 2 }}>
              <Typography component="h3" variant="subtitle1" fontWeight={700} sx={{ mb: 1.25 }}>{label}</Typography>
              {label === '공고 정보' ? (
                <Stack spacing={1.5} divider={<Divider />} sx={{ border: '1px solid', borderColor: 'divider', borderRadius: 2, p: { xs: 1.75, sm: 2 } }}>
                  {postingSections(text).map(({ title, text: body }, index) => (
                    <Box key={index}>
                      {title && (
                        <Typography component="h4" variant="subtitle2" fontWeight={700} sx={{ mb: 0.5 }}>
                          {title}
                        </Typography>
                      )}
                      <Typography variant="body2" sx={paragraphStyle}>{body}</Typography>
                    </Box>
                  ))}
                </Stack>
              ) : (
                <Typography variant="body2" sx={paragraphStyle}>{text}</Typography>
              )}
            </Box>
          ))}
        </Stack>
      </DialogContent>
      <DialogActions sx={{ px: 3, pb: 'calc(12px + env(safe-area-inset-bottom))' }}>
        {job.postingUrl && (
          <Button href={job.postingUrl} target="_blank" rel="noopener noreferrer" endIcon={<OpenInNewRounded />}
            sx={{ mr: 'auto' }}>
            공고 열기
          </Button>
        )}
        {onEdit && <Button variant="contained" onClick={onEdit}>수정</Button>}
      </DialogActions>
    </Dialog>
  )
}
