import { useCallback, useEffect, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import DeleteSweepOutlined from '@mui/icons-material/DeleteSweepOutlined'
import LibraryBooksOutlined from '@mui/icons-material/LibraryBooksOutlined'
import SearchRounded from '@mui/icons-material/SearchRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Chip from '@mui/material/Chip'
import InputAdornment from '@mui/material/InputAdornment'
import MenuItem from '@mui/material/MenuItem'
import Pagination from '@mui/material/Pagination'
import Stack from '@mui/material/Stack'
import Tab from '@mui/material/Tab'
import Tabs from '@mui/material/Tabs'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { deleteSelectedBooks, fetchBooks, fetchMyBookIds } from '../api/odyssey.js'
import { tokens } from '../app/theme.js'
import { useAuth } from '../auth/authContext.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import BookCover from '../features/book/BookCover.jsx'
import BookRegisterDialog from '../features/book/BookRegisterDialog.jsx'
import { BOOK_CATEGORY, BOOK_SCOPE, BOOK_SORT } from '../features/book/bookMeta.js'
import useMemberData from '../hooks/useMemberData.js'

// 로그인 전(둘러보기)에는 서버에 요청하지 않고 빈 페이지를 보여준다.
const EMPTY_PAGE = { items: [], page: 0, totalPages: 0, totalElements: 0 }

/**
 * 학습 목록 (문제집 서재): 책 표지 그리드 + 검색 + 분야·범위·정렬 + 페이지
 * 검색 조건은 URL 에 담아, 책을 보고 뒤로 오면 같은 페이지로 돌아온다.
 * "내가 등록" 탭에서는 선택 삭제·전체 선택(모든 페이지)으로 내 문제집을 한 번에 지운다.
 * @author seulgae
 * @version 1.2, 내가 등록 탭 선택 삭제·전체 선택
 */
export default function BooksPage() {
  const { requireLogin, openLogin } = useAuth()
  const navigate = useNavigate()
  const [params, setParams] = useSearchParams()
  const q = params.get('q') ?? ''
  const category = params.get('category') ?? ''
  const scope = params.get('scope') ?? 'all'
  const sort = params.get('sort') ?? 'latest'
  const page = Math.max(0, Number(params.get('page') ?? 0) || 0)

  const [search, setSearch] = useState(q)
  const [syncedQ, setSyncedQ] = useState(q)
  const [registering, setRegistering] = useState(false)
  const [selection, setSelection] = useState(null) // null: 선택 모드 아님, Set: 고른 문제집 ID
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState(null) // { severity, text }

  // 뒤로 가기 등으로 URL 의 검색어가 바뀌면 입력칸도 맞춘다 (렌더 중 상태 맞추기)
  if (q !== syncedQ) {
    setSyncedQ(q)
    setSearch(q)
  }

  const load = useCallback(() => fetchBooks({ q, category, scope, sort, page }), [q, category, scope, sort, page])
  const { data, error, loading, reload, isGuest } = useMemberData(load, EMPTY_PAGE)

  // 조건을 바꾸면 첫 페이지부터 (페이지 이동만 page 를 유지)
  const update = useCallback(
    (changes) => {
      const next = { q, category, scope, sort, page: 0, ...changes }
      // 탭·검색 조건이 바뀌면 고른 목록도 의미가 달라지므로 선택 모드를 끝낸다 (페이지 이동만 유지)
      if (Object.keys(changes).some((key) => key !== 'page')) setSelection(null)
      const entries = Object.entries(next).filter(
        ([key, value]) => value !== '' && !(key === 'scope' && value === 'all') && !(key === 'sort' && value === 'latest') && !(key === 'page' && value === 0),
      )
      setParams(Object.fromEntries(entries.map(([key, value]) => [key, String(value)])))
    },
    [q, category, scope, sort, setParams],
  )

  // 검색어는 입력이 멈추고 0.3초 뒤에 반영한다
  useEffect(() => {
    if (search.trim() === q) return undefined
    const timer = setTimeout(() => update({ q: search.trim() }), 300)
    return () => clearTimeout(timer)
  }, [search, q, update])

  const items = data?.items ?? []
  const total = data?.totalElements ?? 0
  const selecting = scope === 'mine' && selection !== null
  const allSelected = selecting && total > 0 && selection.size >= total

  /**
   * 문제집 하나를 고르거나 뺀다.
   * @param {number} id 문제집 ID
   */
  const toggle = (id) => {
    const next = new Set(selection)
    if (next.has(id)) next.delete(id)
    else next.add(id)
    setSelection(next)
  }

  /** 검색 조건에 맞는 내 문제집을 모든 페이지에서 고른다. 이미 모두 골랐으면 해제한다. */
  const toggleAll = async () => {
    if (allSelected) {
      setSelection(new Set())
      return
    }
    setBusy(true)
    setNotice(null)
    try {
      setSelection(new Set(await fetchMyBookIds({ q, category })))
    } catch (problem) {
      setNotice({ severity: 'error', text: problem.message })
    } finally {
      setBusy(false)
    }
  }

  /** 확인 후 고른 문제집을 지운다. */
  const removeSelected = async () => {
    const message = `선택한 문제집 ${selection.size}개를 삭제할까요?`
      + '\n내가 구독 중인 문제집은 구독도 취소되어 내 답안·채점 결과·메모·오답 노트가 모두 삭제됩니다.'
      + '\n다른 사람이 구독 중인 문제집은 그 사람의 기록을 지키려고 지우지 않고 숨깁니다.'
      + '\n되돌릴 수 없습니다.'
    if (!window.confirm(message)) return
    setBusy(true)
    setNotice(null)
    try {
      const { deletedCount, hiddenCount } = await deleteSelectedBooks([...selection])
      setNotice({
        severity: 'success',
        text: `${deletedCount}개를 삭제했어요.` + (hiddenCount > 0 ? ` 다른 사람이 구독 중인 ${hiddenCount}개는 숨겼어요.` : ''),
      })
      setSelection(null)
      if (page === 0) reload()
      else update({ page: 0 })
    } catch (problem) {
      setNotice({ severity: 'error', text: problem.message })
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <PageHeader
        title="학습 목록"
        description="AI로 만든 문제집을 책처럼 넘기며 풀어요. 구독하면 학습 진도에 자동으로 올라갑니다."
        addLabel="문제집 등록"
        onAdd={() => requireLogin() && setRegistering(true)}
        extraAction={!isGuest && scope === 'mine' && !selecting && (
          <Button variant="outlined" startIcon={<DeleteSweepOutlined />} disabled={total === 0 || loading}
            onClick={() => {
              setNotice(null)
              setSelection(new Set())
            }}>
            선택 삭제
          </Button>
        )}
      />

      <Stack spacing={1.5} sx={{ mb: 2 }}>
        <TextField
          size="small"
          placeholder="제목·설명·태그 검색"
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          onKeyDown={(event) => event.key === 'Enter' && update({ q: search.trim() })}
          slotProps={{
            input: {
              startAdornment: (
                <InputAdornment position="start">
                  <SearchRounded fontSize="small" />
                </InputAdornment>
              ),
            },
          }}
        />
        <Stack direction="row" spacing={1} sx={{ alignItems: 'center', flexWrap: 'wrap', rowGap: 1 }}>
          {[['', '전체 분야'], ...Object.entries(BOOK_CATEGORY).map(([key, meta]) => [key, meta.label])].map(
            ([value, label]) => (
              <Chip
                key={value || 'all'}
                label={label}
                color={category === value ? 'primary' : 'default'}
                variant={category === value ? 'filled' : 'outlined'}
                onClick={() => update({ category: value })}
              />
            ),
          )}
          <TextField
            select
            size="small"
            value={sort}
            onChange={(event) => update({ sort: event.target.value })}
            sx={{ ml: 'auto !important', minWidth: 130 }}
            aria-label="정렬"
          >
            {BOOK_SORT.map((option) => (
              <MenuItem key={option.value} value={option.value}>
                {option.label}
              </MenuItem>
            ))}
          </TextField>
        </Stack>
        <Tabs value={scope} onChange={(_, value) => update({ scope: value })} sx={{ minHeight: 40 }}>
          {BOOK_SCOPE.map((option) => (
            <Tab key={option.value} value={option.value} label={option.label} sx={{ minHeight: 40 }} />
          ))}
        </Tabs>
      </Stack>

      {selecting && (
        <Stack direction="row" useFlexGap sx={{
          justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 0.75,
          bgcolor: tokens.dangerSoft, border: `1px solid ${tokens.dangerLine}`, borderRadius: 1, p: 1, mb: 1.5,
        }}>
          <Typography variant="body2" color="error.dark" sx={{ fontWeight: 700, px: 0.5 }} role="status">
            {selection.size}개 선택됨
          </Typography>
          <Stack direction="row" useFlexGap sx={{ flexWrap: 'wrap', gap: 0.5 }}>
            <Button disabled={total === 0 || busy} onClick={toggleAll}>
              {allSelected ? '전체 선택 해제' : `전체 선택 (${total})`}
            </Button>
            <Button disabled={busy} onClick={() => setSelection(null)}>취소</Button>
            <Button color="error" variant="contained" disabled={!selection.size || busy} onClick={removeSelected}>
              삭제
            </Button>
          </Stack>
        </Stack>
      )}
      {notice && <Alert severity={notice.severity} sx={{ mb: 1.5 }} onClose={() => setNotice(null)}>{notice.text}</Alert>}

      <LoadState loading={loading} error={error} data={data} onRetry={reload} />

      {data &&
        (items.length === 0 ? (
          <Card>
            <EmptyState
              icon={LibraryBooksOutlined}
              title={
                isGuest
                  ? '로그인하면 문제집을 보고 풀 수 있어요'
                  : q || category
                    ? '조건에 맞는 문제집이 없어요'
                    : scope === 'subscribed'
                      ? '구독한 문제집이 없어요'
                      : scope === 'all'
                        ? '구독하지 않은 문제집이 없어요. 구독한 문제집은 "내 구독" 에 있어요'
                        : '아직 등록된 문제집이 없어요'
              }
              description={isGuest ? undefined : 'AI에게 문제집을 만들어 달라고 한 뒤 등록해 보세요.'}
              action={
                isGuest ? (
                  <Button variant="contained" onClick={openLogin}>
                    로그인하고 시작하기
                  </Button>
                ) : (
                  <Button variant="contained" onClick={() => setRegistering(true)}>
                    문제집 등록
                  </Button>
                )
              }
            />
          </Card>
        ) : (
          <>
            <Box
              sx={{
                display: 'grid',
                gridTemplateColumns: { xs: 'repeat(2, 1fr)', sm: 'repeat(3, 1fr)', md: 'repeat(4, 1fr)' },
                gap: { xs: 2, md: 3 },
              }}
            >
              {items.map((book) => (
                <BookCover key={book.id} book={book} selecting={selecting} selected={Boolean(selection?.has(book.id))}
                  onClick={() => (selecting ? toggle(book.id) : navigate(`/books/${book.id}`))} />
              ))}
            </Box>
            {data.totalPages > 1 && (
              <Stack sx={{ alignItems: 'center', mt: 3 }}>
                <Pagination
                  count={data.totalPages}
                  page={page + 1}
                  onChange={(_, value) => update({ page: value - 1 })}
                  color="primary"
                  shape="rounded"
                  siblingCount={0}
                />
              </Stack>
            )}
          </>
        ))}

      {registering && (
        <BookRegisterDialog
          onClose={() => setRegistering(false)}
          onCreated={(bookId) => {
            setRegistering(false)
            navigate(`/books/${bookId}`)
          }}
        />
      )}
    </>
  )
}
