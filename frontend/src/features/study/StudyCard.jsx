import AddRounded from '@mui/icons-material/AddRounded'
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

/** 학습 항목 카드: 진행률 막대 + 엄지로 누르기 쉬운 -1 / +1 버튼. 문제집 구독 항목은 버튼 대신 "풀러 가기" */
export default function StudyCard({ study, onStep, onEdit }) {
  const status = STUDY_STATUS[study.status]
  const due = study.status === 'COMPLETED' ? null : dDay(study.targetDate)

  return (
    <Card sx={{ p: 2, height: '100%', display: 'flex', flexDirection: 'column', gap: 1.5 }}>
      <ButtonBase onClick={() => onEdit(study)} sx={{ display: 'block', textAlign: 'left', borderRadius: 1 }}>
        <Stack direction="row" spacing={1} sx={{ alignItems: 'center', mb: 0.5 }}>
          <Chip size="small" label={status.label} color={status.color} variant="outlined" />
          {study.bookId != null && <Chip size="small" icon={<LibraryBooksOutlined />} label="문제집" />}
          {study.category && study.bookId == null && (
            <Typography variant="caption" color="text.secondary">
              {study.category}
            </Typography>
          )}
          {due && <Chip size="small" label={`목표 ${due.label}`} color={due.color} sx={{ ml: 'auto !important' }} />}
        </Stack>
        <Typography variant="subtitle1" sx={{ fontWeight: 700, lineHeight: 1.4 }}>
          {study.title}
        </Typography>
      </ButtonBase>

      <Box sx={{ mt: 'auto' }}>
        <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'baseline', mb: 0.75 }}>
          <Typography variant="body2" color="text.secondary">
            {study.currentAmount} / {study.totalAmount} {study.unit}
          </Typography>
          <Typography variant="subtitle1" color="primary" sx={{ fontWeight: 800 }}>
            {study.progressPercent}%
          </Typography>
        </Stack>
        <LinearProgress variant="determinate" value={study.progressPercent} />
        {study.bookId != null ? (
          <Stack direction="row" sx={{ mt: 1.5, justifyContent: 'flex-end' }}>
            <Button size="small" component={RouterLink} to={`/books/${study.bookId}`}>
              풀러 가기
            </Button>
          </Stack>
        ) : (
          <Stack direction="row" spacing={1} sx={{ mt: 1.5, justifyContent: 'flex-end' }}>
            <IconButton
              size="small"
              aria-label="진도 1 줄이기"
              onClick={() => onStep(study, -1)}
              disabled={study.currentAmount <= 0}
              sx={{ border: 1, borderColor: 'divider' }}
            >
              <RemoveRounded fontSize="small" />
            </IconButton>
            <IconButton
              size="small"
              color="primary"
              aria-label="진도 1 늘리기"
              onClick={() => onStep(study, 1)}
              disabled={study.currentAmount >= study.totalAmount}
              sx={{ border: 1, borderColor: 'primary.main' }}
            >
              <AddRounded fontSize="small" />
            </IconButton>
          </Stack>
        )}
      </Box>
    </Card>
  )
}
