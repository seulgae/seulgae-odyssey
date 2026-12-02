import { useState } from 'react'
import CheckCircleRounded from '@mui/icons-material/CheckCircleRounded'
import BusinessOutlined from '@mui/icons-material/BusinessOutlined'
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
import { tokens } from '../../app/theme.js'

/**
 * 채용 공고 카드
 * - 회사·포지션, 기업 형태·직원 수·평점(AI 조사), 지역·경력·마감, 요약·태그, 원문 링크
 * - "지원 현황에 등록"(관심 / 지원 완료) → 체크 표시, 다시 누르면 해제(관심·지원 완료 단계만)
 * @author seulgae
 * @version 1.0, 회사와 마감일을 상단에 배치하고 본문과 지원 동작을 구분
 * @see "JobPostingsPage"
 */
export default function JobPostingCard({ posting, onChanged }) {
  const [menu, setMenu] = useState(null)
  const [manage, setManage] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  const due = deadlineLabel(posting.deadlineDate)
  const registered = posting.applicationId != null

  /**
   * 공고 변경을 요청하고 성공하면 목록을 갱신한다.
   * @param {() => Promise<unknown>} action 공고 변경 요청
   */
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

  /**
   * 공고를 선택한 상태로 지원 현황에 등록한다.
   * @param {string} status 등록할 지원 상태
   * @returns {Promise<void>} 등록 요청 처리 결과
   */
  const apply = (status) => run(() => applyJobPosting(posting.id, status))
  /** 지원 현황 연결을 해제하기 전에 사용자에게 확인한다. */
  const unapply = () => {
    const message =
      '체크를 풀까요?\n공고에서 만든 기록은 회사 지원 현황에서도 지워지고, 직접 넣어 둔 기록은 연결만 끊깁니다.'
    if (window.confirm(message)) run(() => unapplyJobPosting(posting.id))
  }
  /** 공고 삭제를 확인한 뒤 삭제를 요청한다. */
  const remove = () => {
    if (window.confirm('공고를 삭제할까요? 지원 현황에 담은 기록은 남습니다.')) run(() => deleteJobPosting(posting.id))
  }

  const facts = [
    posting.companyType && COMPANY_TYPE[posting.companyType],
    posting.employeeCount != null && `${posting.employeeCount.toLocaleString()}명`,
  ].filter(Boolean)
  const details = [
    posting.location, CAREER_LEVEL[posting.careerLevel], posting.employmentType, posting.remote && '재택 가능', posting.source,
  ].filter(Boolean)

  return (
    <Card component="article" sx={{ p: { xs: 1.5, sm: 2 }, display: 'flex', flexDirection: 'column', gap: 1.25, height: '100%' }}>
      <Stack direction="row" sx={{ alignItems: 'center', gap: { xs: 0.75, sm: 1 }, minHeight: 40 }}>
        <Box sx={{
          width: 36, height: 36, borderRadius: 0.75, bgcolor: tokens.accentSoft, color: 'primary.dark',
          display: 'grid', placeItems: 'center', flexShrink: 0,
        }}>
          <BusinessOutlined fontSize="small" />
        </Box>
        <Box sx={{ flex: 1, minWidth: 0 }}>
          <Typography variant="body2" color="primary.dark" sx={{ fontWeight: 750, overflowWrap: 'anywhere' }}>
            {posting.companyName}
          </Typography>
        </Box>
        <Chip size="small" label={due.label} title={posting.deadlineDate ?? undefined} color={due.color}
          variant={due.color === 'default' ? 'outlined' : 'filled'} />
        {posting.mine && (
          <IconButton size="small" aria-label="공고 관리" onClick={(event) => setManage(event.currentTarget)}
            sx={{ width: 40, height: 40, mr: -0.5 }}>
            <MoreVertRounded fontSize="small" />
          </IconButton>
        )}
      </Stack>

      <Typography component="h3" variant="h6" sx={{ lineHeight: 1.35, wordBreak: 'keep-all', overflowWrap: 'anywhere' }}>
        {posting.positionTitle}
      </Typography>

      {details.length > 0 && (
        <Typography variant="body2" color="text.secondary">
          {details.join(' · ')}
        </Typography>
      )}

      {(facts.length > 0 || posting.jobplanetRating != null) && (
        <Stack direction="row" sx={{ flexWrap: 'wrap', gap: 0.75, alignItems: 'center' }}>
          {facts.map((fact) => (
            <Chip key={fact} size="small" label={fact} variant="outlined" />
          ))}
          {posting.jobplanetRating != null && (
            <Tooltip title="AI가 조사한 잡플래닛 평점입니다. 틀릴 수 있어요.">
              <Chip size="small" variant="outlined" label={`★ ${Number(posting.jobplanetRating).toFixed(1)}`} />
            </Tooltip>
          )}
          <Typography variant="caption" color="text.secondary">
            AI 조사
            {posting.evidenceUrl && (
              <>
                {' · '}
                <Link href={posting.evidenceUrl} target="_blank" rel="noopener noreferrer">
                  출처
                </Link>
              </>
            )}
          </Typography>
        </Stack>
      )}

      {posting.summary && (
        <Typography
          variant="body2"
          sx={{ lineHeight: 1.55, whiteSpace: 'pre-line', display: '-webkit-box', WebkitLineClamp: 3,
            WebkitBoxOrient: 'vertical', overflow: 'hidden', overflowWrap: 'anywhere' }}
        >
          {posting.summary}
        </Typography>
      )}
      {posting.tags.length > 0 && (
        <Stack direction="row" useFlexGap sx={{ flexWrap: 'wrap', gap: 0.5 }}>
          {posting.tags.map((tag, index) => (
            <Box key={`${tag}-${index}`} component="span" sx={{
              typography: 'caption', bgcolor: tokens.surfaceSoft, color: 'text.secondary', px: 0.75, py: 0.25,
              borderRadius: 0.5, overflowWrap: 'anywhere',
            }}>
              {tag}
            </Box>
          ))}
        </Stack>
      )}

      {error && <Alert severity="warning">{error.message}</Alert>}

      <Stack direction="row" useFlexGap sx={{
        mt: 'auto', pt: 1, gap: 0.75, flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between',
        borderTop: 1, borderColor: 'divider', '& .MuiButton-root': { minHeight: 40 },
      }}>
        <Button size="small" href={posting.postingUrl} target="_blank" rel="noopener noreferrer" endIcon={<OpenInNewRounded />}>
          원문 보기
        </Button>
        {registered ? (
          <Button size="small" color="primary" variant="outlined" startIcon={<CheckCircleRounded />}
            aria-label="지원 현황 연결 해제" onClick={unapply} disabled={busy}>
            등록됨 · {JOB_STATUS[posting.applicationStatus]?.label ?? posting.applicationStatus}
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
