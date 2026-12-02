import { useCallback, useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import CampaignOutlined from '@mui/icons-material/CampaignOutlined'
import AutoAwesomeOutlined from '@mui/icons-material/AutoAwesomeOutlined'
import CloseRounded from '@mui/icons-material/CloseRounded'
import SearchRounded from '@mui/icons-material/SearchRounded'
import TuneRounded from '@mui/icons-material/TuneRounded'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Drawer from '@mui/material/Drawer'
import FormControlLabel from '@mui/material/FormControlLabel'
import IconButton from '@mui/material/IconButton'
import InputAdornment from '@mui/material/InputAdornment'
import MenuItem from '@mui/material/MenuItem'
import Pagination from '@mui/material/Pagination'
import Stack from '@mui/material/Stack'
import Switch from '@mui/material/Switch'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { fetchJobPostings } from '../api/odyssey.js'
import { useAuth } from '../auth/authContext.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import FindPostingsDialog from '../features/posting/FindPostingsDialog.jsx'
import JobFilterForm from '../features/posting/JobFilterForm.jsx'
import JobPostingCard from '../features/posting/JobPostingCard.jsx'
import { activeFilterCount, filterToEntries, paramsToFilter, POSTING_SORT } from '../features/posting/postingMeta.js'
import useMemberData from '../hooks/useMemberData.js'
import { tokens } from '../app/theme.js'

const EMPTY_PAGE = { items: [], page: 0, totalPages: 0, totalElements: 0 }

/**
 * 채용 공고 (공용): 검색 + 필터(프롬프트와 같은 조건) + 마감 지난 공고 토글 + 정렬 + 페이지
 * 조건은 URL 에 담아 뒤로 가기·공유 시 그대로 보인다.
 * @author seulgae
 * @version 1.0, 검색·정렬 도구와 채용 공고 결과 배치 개선
 * @see JobPostingCard
 */
export default function JobPostingsPage() {
  const { requireLogin, openLogin } = useAuth()
  const [params, setParams] = useSearchParams()
  const q = params.get('q') ?? ''
  const sort = params.get('sort') ?? 'deadline'
  const includeClosed = params.get('includeClosed') === 'true'
  const queryString = params.toString()
  const filter = useMemo(() => paramsToFilter(new URLSearchParams(queryString)), [queryString])

  const [search, setSearch] = useState(q)
  const [syncedQ, setSyncedQ] = useState(q)
  const [filterOpen, setFilterOpen] = useState(false)
  const [draft, setDraft] = useState(filter)
  const [finding, setFinding] = useState(false)

  if (q !== syncedQ) {
    setSyncedQ(q)
    setSearch(q)
  }

  const load = useCallback(() => {
    const query = new URLSearchParams(queryString)
    if (!query.has('sort')) query.set('sort', 'deadline')
    return fetchJobPostings(query.toString())
  }, [queryString])
  const { data, error, loading, reload, isGuest } = useMemberData(load, EMPTY_PAGE)

  // 조건을 바꾸면 첫 페이지부터
  const update = useCallback(
    (changes) => {
      const next = { q, sort, includeClosed, page: 0, filter, ...changes }
      const entries = filterToEntries(next.filter)
      if (next.q) entries.push(['q', next.q])
      if (next.sort !== 'deadline') entries.push(['sort', next.sort])
      if (next.includeClosed) entries.push(['includeClosed', 'true'])
      if (next.page > 0) entries.push(['page', String(next.page)])
      setParams(new URLSearchParams(entries))
    },
    [q, sort, includeClosed, filter, setParams],
  )

  useEffect(() => {
    if (search.trim() === q) return undefined
    const timer = setTimeout(() => update({ q: search.trim() }), 300)
    return () => clearTimeout(timer)
  }, [search, q, update])

  const filterCount = activeFilterCount(filter)
  const items = data?.items ?? []
  const hasSearchConditions = Boolean(q || filterCount)

  /** 검색과 필터를 초기화하고 첫 페이지를 표시한다. */
  const resetSearch = () => {
    setSearch('')
    update({ q: '', filter: paramsToFilter(new URLSearchParams()) })
  }

  return (
    <>
      <PageHeader
        title="채용 공고"
        icon={CampaignOutlined}
        description="마음에 드는 공고를 지원 현황에 담아요."
        actionIcon={AutoAwesomeOutlined}
        addLabel="AI로 공고 찾기"
        onAdd={() => requireLogin() && setFinding(true)}
      />

      <Card sx={{ mb: 2, p: { xs: 1.5, sm: 2 } }}>
        <Stack spacing={1.25}>
          <TextField
            placeholder="회사, 포지션, 기술로 검색"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            onKeyDown={(event) => event.key === 'Enter' && update({ q: search.trim() })}
            slotProps={{
              htmlInput: { 'aria-label': '채용 공고 검색' },
              input: {
                sx: { minHeight: 46, bgcolor: tokens.surfaceSoft },
                startAdornment: (
                  <InputAdornment position="start">
                    <SearchRounded fontSize="small" />
                  </InputAdornment>
                ),
                endAdornment: search && (
                  <InputAdornment position="end">
                    <IconButton size="small" aria-label="검색어 지우기" onClick={() => {
                      setSearch('')
                      if (q) update({ q: '' })
                    }}>
                      <CloseRounded fontSize="small" />
                    </IconButton>
                  </InputAdornment>
                ),
              },
            }}
          />
          <Stack direction="row" sx={{ alignItems: 'center', flexWrap: 'wrap', gap: 1 }}>
            <Button
              variant={filterCount ? 'contained' : 'outlined'}
              size="small"
              startIcon={<TuneRounded />}
              onClick={() => {
                setDraft(filter)
                setFilterOpen(true)
              }}
              sx={{ minHeight: 40 }}
            >
              {filterCount ? `필터 ${filterCount}개 적용` : '필터'}
            </Button>
            <FormControlLabel
              control={<Switch size="small" checked={includeClosed} onChange={(event) => update({ includeClosed: event.target.checked })} />}
              label={<Typography variant="body2">마감 공고 포함</Typography>}
              sx={{ m: 0 }}
            />
            <TextField
              select
              size="small"
              label="정렬"
              value={sort}
              onChange={(event) => update({ sort: event.target.value })}
              sx={{ ml: { sm: 'auto' }, width: { xs: '100%', sm: 152 }, mt: { xs: 0.5, sm: 0 } }}
            >
              {POSTING_SORT.map((option) => (
                <MenuItem key={option.value} value={option.value}>
                  {option.label}
                </MenuItem>
              ))}
            </TextField>
          </Stack>
        </Stack>
      </Card>

      <LoadState loading={loading} error={error} data={data} onRetry={reload} />

      {data &&
        (items.length === 0 ? (
          <Card>
            <EmptyState
              icon={CampaignOutlined}
              title={
                isGuest
                  ? '로그인하면 채용 공고를 보고 모을 수 있어요'
                  : hasSearchConditions
                    ? '조건에 맞는 공고가 없어요'
                    : '아직 모은 공고가 없어요'
              }
              description={isGuest ? undefined : hasSearchConditions
                ? '검색어나 필터를 바꾸면 다른 공고를 볼 수 있어요.'
                : '조건을 정해 AI에게 공고를 찾아 달라고 해 보세요.'}
              action={
                isGuest ? (
                  <Button variant="contained" onClick={openLogin}>
                    로그인하고 시작하기
                  </Button>
                ) : hasSearchConditions ? (
                  <Button variant="outlined" onClick={resetSearch}>검색 조건 초기화</Button>
                ) : (
                  <Button variant="contained" onClick={() => setFinding(true)}>
                    AI로 공고 찾기
                  </Button>
                )
              }
            />
          </Card>
        ) : (
          <>
            <Typography component="h2" variant="subtitle2" sx={{ mb: 1, color: 'text.secondary' }}>
              공고 <Box component="span" sx={{ color: 'primary.dark', fontWeight: 800 }}>{data.totalElements.toLocaleString()}건</Box>
            </Typography>
            <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: 'repeat(2, 1fr)' }, gap: { xs: 1.5, md: 2 } }}>
              {items.map((posting) => (
                <JobPostingCard key={posting.id} posting={posting} onChanged={reload} />
              ))}
            </Box>
            {data.totalPages > 1 && (
              <Stack sx={{ alignItems: 'center', mt: 3 }}>
                <Pagination
                  count={data.totalPages}
                  page={data.page + 1}
                  aria-label="채용 공고 페이지"
                  onChange={(_, value) => update({ page: value - 1 })}
                  color="primary"
                  shape="rounded"
                  siblingCount={0}
                />
              </Stack>
            )}
          </>
        ))}

      <Drawer
        anchor="bottom"
        open={filterOpen}
        onClose={() => setFilterOpen(false)}
        slotProps={{ paper: { sx: { borderTopLeftRadius: 20, borderTopRightRadius: 20, p: 2, pb: 'calc(16px + env(safe-area-inset-bottom))', maxWidth: 640, mx: 'auto' } } }}
      >
        <Typography variant="subtitle1" sx={{ fontWeight: 800, mb: 2 }}>
          공고 필터
        </Typography>
        <JobFilterForm value={draft} onChange={setDraft} />
        <Stack direction="row" spacing={1} sx={{ mt: 2, justifyContent: 'flex-end' }}>
          <Button
            color="inherit"
            onClick={() => {
              setFilterOpen(false)
              update({ filter: paramsToFilter(new URLSearchParams()) })
            }}
          >
            초기화
          </Button>
          <Button
            variant="contained"
            onClick={() => {
              setFilterOpen(false)
              update({ filter: draft })
            }}
          >
            적용
          </Button>
        </Stack>
      </Drawer>

      {finding && <FindPostingsDialog onClose={() => setFinding(false)} onImported={reload} />}
    </>
  )
}
