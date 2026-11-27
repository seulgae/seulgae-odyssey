import { useState } from 'react'
import CheckCircleRounded from '@mui/icons-material/CheckCircleRounded'
import MoreVertRounded from '@mui/icons-material/MoreVertRounded'
import OpenInNewRounded from '@mui/icons-material/OpenInNewRounded'
import PlaylistAddRounded from '@mui/icons-material/PlaylistAddRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Chip from '@mui/material/Chip'
import IconButton from '@mui/material/IconButton'
import Link from '@mui/material/Link'
import Menu from '@mui/material/Menu'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import Tooltip from '@mui/material/Tooltip'
import Typography from '@mui/material/Typography'
import { applyJobPosting, deleteJobPosting, unapplyJobPosting } from '../../api/odyssey.js'
import { JOB_STATUS } from '../job/jobMeta.js'
import { CAREER_LEVEL, COMPANY_TYPE, deadlineLabel } from './postingMeta.js'

/**
 * 채용 공고 카드
 * - 회사·포지션, 기업 형태·직원 수·평점(GPT 조사), 지역·경력·마감, 요약·태그, 원문 링크
 * - "지원 현황에 등록"(관심 / 지원 완료) → 체크 표시, 다시 누르면 해제(관심·지원 완료 단계만)
 * @author seulgae
 * @version 1.0, 채용 공고
 */
export default function JobPostingCard({ posting, onChanged }) {
  const [menu, setMenu] = useState(null)
  const [manage, setManage] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  const due = deadlineLabel(posting.deadlineDate)
  const registered = posting.applicationId != null

  const run = async (action) => {
    setBusy(true)
    setError(null)
    setMenu(null)
    setManage(null)
    try {
      await action()
      onChanged()
    } catch (e) {
      setError(e)
    } finally {
      setBusy(false)
    }
  }

  const apply = (status) => run(() => applyJobPosting(posting.id, status))
  const unapply = () => {
    const message =
      '체크를 풀까요?\n공고에서 만든 기록은 회사 지원 현황에서도 지워지고, 직접 넣어 둔 기록은 연결만 끊깁니다.'
    if (window.confirm(message)) run(() => unapplyJobPosting(posting.id))
  }
  const remove = () => {
    if (window.confirm('공고를 삭제할까요? 지원 현황에 담은 기록은 남습니다.')) run(() => deleteJobPosting(posting.id))
  }

  const facts = [
    posting.companyType && COMPANY_TYPE[posting.companyType],
    posting.employeeCount != null && `${posting.employeeCount.toLocaleString()}명`,
  ].filter(Boolean)

  return (
    <Card sx={{ p: 2, display: 'flex', flexDirection: 'column', gap: 1.25, height: '100%' }}>
      <Stack direction="row" spacing={1} sx={{ alignItems: 'flex-start' }}>
        <Box sx={{ flex: 1, minWidth: 0 }}>
          <Typography variant="body2" color="text.secondary" sx={{ fontWeight: 700 }} noWrap>
            {posting.companyName}
          </Typography>
          <Typography variant="subtitle1" sx={{ fontWeight: 800, lineHeight: 1.4, wordBreak: 'keep-all' }}>
            {posting.positionTitle}
          </Typography>
        </Box>
        <Chip size="small" label={due.label} color={due.color} variant={due.color === 'default' ? 'outlined' : 'filled'} />
        {posting.mine && (
          <IconButton size="small" aria-label="공고 관리" onClick={(event) => setManage(event.currentTarget)}>
            <MoreVertRounded fontSize="small" />
          </IconButton>
        )}
      </Stack>

      <Stack direction="row" sx={{ flexWrap: 'wrap', gap: 0.75, alignItems: 'center' }}>
        {facts.map((fact) => (
          <Chip key={fact} size="small" label={fact} variant="outlined" />
        ))}
        {posting.jobplanetRating != null && (
          <Tooltip title="GPT가 조사한 잡플래닛 평점입니다. 틀릴 수 있어요.">
            <Chip size="small" variant="outlined" label={`★ ${Number(posting.jobplanetRating).toFixed(1)}`} />
          </Tooltip>
        )}
        {(facts.length > 0 || posting.jobplanetRating != null) && (
          <Typography variant="caption" color="text.secondary">
            GPT 조사
            {posting.evidenceUrl && (
              <>
                {' · '}
                <Link href={posting.evidenceUrl} target="_blank" rel="noopener noreferrer">
                  출처
                </Link>
              </>
            )}
          </Typography>
        )}
      </Stack>

      <Typography variant="body2" color="text.secondary">
        {[posting.location, CAREER_LEVEL[posting.careerLevel], posting.employmentType, posting.remote && '재택 가능', posting.source]
          .filter(Boolean)
          .join(' · ')}
      </Typography>

      {posting.summary && (
        <Typography
          variant="body2"
          sx={{ whiteSpace: 'pre-line', display: '-webkit-box', WebkitLineClamp: 3, WebkitBoxOrient: 'vertical', overflow: 'hidden' }}
        >
          {posting.summary}
        </Typography>
      )}
      {posting.tags.length > 0 && (
        <Typography variant="caption" color="text.secondary">
          {posting.tags.map((tag) => `#${tag}`).join(' ')}
        </Typography>
      )}

      {error && <Alert severity="warning">{error.message}</Alert>}

      <Stack direction="row" spacing={1} sx={{ mt: 'auto', pt: 0.5, alignItems: 'center' }}>
        <Button size="small" href={posting.postingUrl} target="_blank" rel="noopener noreferrer" endIcon={<OpenInNewRounded />}>
          원문 보기
        </Button>
        <Box sx={{ flex: 1 }} />
        {registered ? (
          <Button size="small" color="primary" startIcon={<CheckCircleRounded />} onClick={unapply} disabled={busy}>
            지원 현황에 있음 · {JOB_STATUS[posting.applicationStatus]?.label ?? posting.applicationStatus}
          </Button>
        ) : (
          <Button
            size="small"
            variant="contained"
            startIcon={<PlaylistAddRounded />}
            onClick={(event) => setMenu(event.currentTarget)}
            disabled={busy}
          >
            지원 현황에 등록
          </Button>
        )}
      </Stack>

      <Menu anchorEl={menu} open={Boolean(menu)} onClose={() => setMenu(null)}>
        <MenuItem onClick={() => apply('INTERESTED')}>관심으로 등록</MenuItem>
        <MenuItem onClick={() => apply('APPLIED')}>지원 완료로 등록</MenuItem>
      </Menu>
      <Menu anchorEl={manage} open={Boolean(manage)} onClose={() => setManage(null)}>
        <MenuItem onClick={remove} sx={{ color: 'error.main' }}>
          공고 삭제
        </MenuItem>
      </Menu>
    </Card>
  )
}
