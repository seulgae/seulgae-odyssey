import AddRounded from '@mui/icons-material/AddRounded'
import AssignmentLateOutlined from '@mui/icons-material/AssignmentLateOutlined'
import ArrowForwardRounded from '@mui/icons-material/ArrowForwardRounded'
import EditOutlined from '@mui/icons-material/EditOutlined'
import LibraryBooksOutlined from '@mui/icons-material/LibraryBooksOutlined'
import RemoveRounded from '@mui/icons-material/RemoveRounded'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import ButtonBase from '@mui/material/ButtonBase'
import Card from '@mui/material/Card'
import Chip from '@mui/material/Chip'
import IconButton from '@mui/material/IconButton'
import LinearProgress from '@mui/material/LinearProgress'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { Link as RouterLink } from 'react-router-dom'
import { dDay } from '../../utils/date.js'
import { STUDY_STATUS } from './studyMeta.js'
import { tokens } from '../../app/theme.js'

/**
 * 학습 상태와 진행률을 표시하고 수동 진도 조절 또는 구독 문제집으로 연결한다.
 * @author seulgae
 * @version 1.1, 문제집 카드에 오답 노트 링크
 * @see "StudiesPage"
 */
export default function StudyCard({ study, onStep, onEdit }) {
  const status = STUDY_STATUS[study.status]
  const due = study.status === 'COMPLETED' ? null : dDay(study.targetDate)

  return (
    <Card component="article" sx={{ p: { xs: 1.5, sm: 2 }, height: '100%', display: 'flex', flexDirection: 'column', gap: 1.25 }}>
      <Stack direction="row" useFlexGap sx={{ alignItems: 'center', flexWrap: 'wrap', gap: 0.75 }}>
        <Chip size="small" label={status.label} color={status.color} variant={study.status === 'COMPLETED' ? 'filled' : 'outlined'} />
        {study.bookId != null && <Chip size="small" icon={<LibraryBooksOutlined />} label="문제집" />}
        {study.category && study.bookId == null && (
          <Typography variant="caption" color="text.secondary" sx={{ overflowWrap: 'anywhere' }}>
            {study.category}
          </Typography>
        )}
        {due && <Chip size="small" label={`목표 ${due.label}`} color={due.color} variant="outlined" sx={{ ml: 'auto' }} />}
      </Stack>
      <Typography component="h2" variant="subtitle1" sx={{ fontWeight: 750, lineHeight: 1.4 }}>
        <ButtonBase aria-label={`${study.title} 수정`} onClick={() => onEdit(study)} sx={{
          display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 1,
          width: '100%', textAlign: 'left', borderRadius: 0.75, minHeight: 44, overflowWrap: 'anywhere',
          '&:hover, &.Mui-focusVisible': { bgcolor: tokens.accentSoft },
        }}>
          <span>{study.title}</span>
          <EditOutlined fontSize="small" sx={{ flexShrink: 0, color: 'text.secondary', mr: 0.5 }} />
        </ButtonBase>
      </Typography>

      <Box sx={{ mt: 'auto', borderRadius: 1, bgcolor: tokens.surfaceSoft, p: 1.25 }}>
        <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'baseline', gap: 1, mb: 0.75 }}>
          <Typography variant="body2" color="text.secondary">
            {study.currentAmount} / {study.totalAmount} {study.unit}
          </Typography>
          <Typography variant="h5" color="primary.dark" sx={{ fontWeight: 800, fontVariantNumeric: 'tabular-nums' }}>
            {study.progressPercent}%
          </Typography>
        </Stack>
        <LinearProgress aria-label={`${study.title} 진행률`} variant="determinate" value={study.progressPercent} />
        {study.bookId != null ? (
          <Stack direction="row" sx={{ mt: 1, justifyContent: 'space-between', alignItems: 'center' }}>
            <Button component={RouterLink} to={`/books/${study.bookId}/wrong-notes`} color="error"
              startIcon={<AssignmentLateOutlined />} sx={{ minHeight: 44, fontWeight: 700 }}>
              오답 노트
            </Button>
            <Button component={RouterLink} to={`/books/${study.bookId}`} endIcon={<ArrowForwardRounded />} sx={{ minHeight: 44 }}>
              풀러 가기
            </Button>
          </Stack>
        ) : (
          <Stack direction="row" spacing={0.75} sx={{ mt: 1.25, justifyContent: 'flex-end' }}>
            <IconButton
              size="small"
              aria-label="진도 1 줄이기"
              onClick={() => onStep(study, -1)}
              disabled={study.currentAmount <= 0}
              sx={{ width: 44, height: 44, borderRadius: 0.75, bgcolor: 'background.paper', border: 1, borderColor: 'divider' }}
            >
              <RemoveRounded fontSize="small" />
            </IconButton>
            <IconButton
              size="small"
              color="primary"
              aria-label="진도 1 늘리기"
              onClick={() => onStep(study, 1)}
              disabled={study.currentAmount >= study.totalAmount}
              sx={{
                width: 44, height: 44, borderRadius: 0.75, bgcolor: 'primary.main', color: 'primary.contrastText',
                '&:hover': { bgcolor: 'primary.dark' }, '&.Mui-disabled': { bgcolor: 'action.disabledBackground' },
              }}
            >
              <AddRounded fontSize="small" />
            </IconButton>
          </Stack>
        )}
      </Box>
    </Card>
  )
}
