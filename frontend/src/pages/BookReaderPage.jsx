import { useCallback, useState } from 'react'
import { useLocation, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import ArrowBackRounded from '@mui/icons-material/ArrowBackRounded'
import ChevronLeftRounded from '@mui/icons-material/ChevronLeftRounded'
import ChevronRightRounded from '@mui/icons-material/ChevronRightRounded'
import LibraryBooksOutlined from '@mui/icons-material/LibraryBooksOutlined'
import RateReviewOutlined from '@mui/icons-material/RateReviewOutlined'
import StickyNote2Outlined from '@mui/icons-material/StickyNote2Outlined'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Chip from '@mui/material/Chip'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogContentText from '@mui/material/DialogContentText'
import DialogTitle from '@mui/material/DialogTitle'
import IconButton from '@mui/material/IconButton'
import LinearProgress from '@mui/material/LinearProgress'
import List from '@mui/material/List'
import ListItemButton from '@mui/material/ListItemButton'
import ListItemText from '@mui/material/ListItemText'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { DATA_CHANGED_EVENT } from '../api/client.js'
import { fetchBook, fetchChapter, subscribeBook, unsubscribeBook } from '../api/odyssey.js'
import { tokens } from '../app/theme.js'
import { useAuth } from '../auth/authContext.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import BookManageMenu from '../features/book/BookManageMenu.jsx'
import GradingDialog from '../features/book/GradingDialog.jsx'
import MarkdownView from '../features/book/MarkdownView.jsx'
import MemoDrawer from '../features/book/MemoDrawer.jsx'
import QuestionCard from '../features/book/QuestionCard.jsx'
import { BOOK_CATEGORY } from '../features/book/bookMeta.js'
import useMemberData from '../hooks/useMemberData.js'

// "서술형 n · 메모 m" (기다리는 것만)
function gradingCountLabel(info) {
  const parts = []
  if (info.pendingGradeCount > 0) parts.push(`서술형 ${info.pendingGradeCount}`)
  if (info.pendingMemoCount > 0) parts.push(`메모 ${info.pendingMemoCount}`)
  return parts.length > 0 ? ` (${parts.join(' · ')})` : ''
}

/**
 * 문제집 보기: 목차 · 챕터 본문(md) · 문제 카드 · 이전/다음 챕터
 * 위쪽에서 구독/구독 취소, 메모, AI 채점, (등록자) 관리 메뉴를 쓴다.
 * 메모는 채팅처럼 남기고, AI 채점 프롬프트에 함께 들어가 설명을 받는다.
 * 보고 있는 챕터는 URL(?chapter=n)에 담는다.
 * @author seulgae
 * @version 1.1, 문제집 메모
 */
export default function BookReaderPage() {
  const { bookId } = useParams()
  const [params, setParams] = useSearchParams()
  const navigate = useNavigate()
  const location = useLocation()
  const { openLogin } = useAuth()
  const seq = Math.max(1, Number(params.get('chapter') ?? 1) || 1)

  const loadBook = useCallback(() => fetchBook(bookId), [bookId])
  const loadChapter = useCallback(() => fetchChapter(bookId, seq), [bookId, seq])
  const book = useMemberData(loadBook, null)
  const chapter = useMemberData(loadChapter, null)

  const [confirmLeave, setConfirmLeave] = useState(false)
  const [grading, setGrading] = useState(false)
  const [memoOpen, setMemoOpen] = useState(false)
  const [memoQuestion, setMemoQuestion] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  const goBack = () => (location.key !== 'default' ? navigate(-1) : navigate('/books'))
  const goChapter = (next) => {
    setParams(next === 1 ? {} : { chapter: String(next) })
    window.scrollTo({ top: 0 })
  }
  const refresh = () => {
    book.reload()
    chapter.reload()
  }
  const openMemo = (question = null) => {
    setMemoQuestion(question)
    setMemoOpen(true)
  }

  const run = async (action) => {
    setBusy(true)
    setError(null)
    try {
      await action()
    } catch (e) {
      setError(e)
    } finally {
      setBusy(false)
    }
  }

  const subscribe = () =>
    run(async () => {
      await subscribeBook(bookId)
      window.dispatchEvent(new Event(DATA_CHANGED_EVENT))
    })

  const unsubscribe = () =>
    run(async () => {
      const result = await unsubscribeBook(bookId)
      setConfirmLeave(false)
      if (result.bookDeleted) navigate('/books', { replace: true })
      else window.dispatchEvent(new Event(DATA_CHANGED_EVENT))
    })

  if (book.isGuest) {
    return (
      <Card>
        <EmptyState
          icon={LibraryBooksOutlined}
          title="로그인하면 문제집을 보고 풀 수 있어요"
          action={
            <Button variant="contained" onClick={openLogin}>
              로그인하고 시작하기
            </Button>
          }
        />
      </Card>
    )
  }

  const info = book.data
  if (!info) {
    return <LoadState loading={book.loading} error={book.error} data={info} onRetry={book.reload} />
  }

  const toc = (
    <List dense disablePadding>
      {info.chapters.map((item) => (
        <ListItemButton
          key={item.seq}
          selected={item.seq === seq}
          onClick={() => goChapter(item.seq)}
          sx={{ borderRadius: 1.5, mb: 0.25 }}
        >
          <ListItemText
            primary={item.title}
            secondary={item.questionCount > 0 ? `문제 ${item.questionCount}개` : '읽기'}
            slotProps={{ primary: { sx: { fontWeight: item.seq === seq ? 700 : 500, fontSize: 14 } } }}
          />
        </ListItemButton>
      ))}
    </List>
  )

  const current = chapter.data && chapter.data.seq === seq ? chapter.data : null

  return (
    <>
      <Stack direction="row" spacing={1} sx={{ alignItems: 'flex-start', mb: 2 }}>
        <IconButton aria-label="목록으로" onClick={goBack} sx={{ mt: 0.25 }}>
          <ArrowBackRounded />
        </IconButton>
        <Box sx={{ flex: 1, minWidth: 0 }}>
          <Stack direction="row" spacing={0.75} sx={{ alignItems: 'center', flexWrap: 'wrap', rowGap: 0.5 }}>
            <Chip size="small" label={BOOK_CATEGORY[info.category]?.label ?? info.category} color="primary" variant="outlined" />
            {info.hidden && <Chip size="small" label="숨김" />}
            {info.tags.map((tag) => (
              <Typography key={tag} variant="caption" color="text.secondary">
                #{tag}
              </Typography>
            ))}
          </Stack>
          <Typography variant="h5" component="h1" sx={{ mt: 0.5, wordBreak: 'keep-all' }}>
            {info.title}
          </Typography>
          {info.description && (
            <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
              {info.description}
            </Typography>
          )}
          <Typography variant="caption" color="text.secondary" component="div" sx={{ mt: 0.5 }}>
            챕터 {info.chapterCount}개 · 문제 {info.questionCount}개 · 구독 {info.subscriberCount}명
          </Typography>
        </Box>
        {info.mine && <BookManageMenu book={info} onChanged={refresh} onDeleted={() => navigate('/books', { replace: true })} />}
      </Stack>

      <Card sx={{ p: 2, mb: 2 }}>
        {info.subscribed ? (
          <Stack spacing={1.5}>
            <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center' }}>
              <Box sx={{ flex: 1 }}>
                <Stack direction="row" sx={{ justifyContent: 'space-between', mb: 0.5 }}>
                  <Typography variant="body2" color="text.secondary">
                    내 진도 (학습 진도에 연결됨)
                  </Typography>
                  <Typography variant="body2" color="primary" sx={{ fontWeight: 800 }}>
                    {info.progressPercent ?? 0}%
                  </Typography>
                </Stack>
                <LinearProgress variant="determinate" value={info.progressPercent ?? 0} />
              </Box>
            </Stack>
            <Stack direction="row" spacing={1} sx={{ justifyContent: 'flex-end', flexWrap: 'wrap', rowGap: 1 }}>
              <Button size="small" variant="outlined" startIcon={<StickyNote2Outlined />} onClick={() => openMemo()}>
                메모{info.pendingMemoCount > 0 ? ` (${info.pendingMemoCount})` : ''}
              </Button>
              <Button size="small" variant="outlined" startIcon={<RateReviewOutlined />} onClick={() => setGrading(true)}>
                AI 채점{gradingCountLabel(info)}
              </Button>
              <Button size="small" color="inherit" onClick={() => setConfirmLeave(true)} disabled={busy}>
                구독 취소
              </Button>
            </Stack>
          </Stack>
        ) : (
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5} sx={{ alignItems: { sm: 'center' } }}>
            <Typography variant="body2" color="text.secondary" sx={{ flex: 1 }}>
              구독하면 학습 진도에 추가되고, 답을 낼 때마다 진도가 채워집니다. 구독 전에는 풀어 보기만 할 수 있어요.
            </Typography>
            <Button variant="contained" onClick={subscribe} disabled={busy || info.hidden}>
              구독하기
            </Button>
          </Stack>
        )}
        {error && (
          <Alert severity="error" sx={{ mt: 1.5 }}>
            {error.message}
          </Alert>
        )}
      </Card>

      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '240px 1fr' }, gap: { xs: 2, md: 3 }, alignItems: 'start' }}>
        <Box sx={{ display: { xs: 'none', md: 'block' }, position: 'sticky', top: tokens.headerHeight + 16 }}>
          <Typography variant="overline" color="text.secondary" sx={{ px: 1 }}>
            목차
          </Typography>
          {toc}
        </Box>
        <TextField
          select
          size="small"
          label="챕터"
          value={seq}
          onChange={(event) => goChapter(Number(event.target.value))}
          sx={{ display: { xs: 'flex', md: 'none' } }}
        >
          {info.chapters.map((item) => (
            <MenuItem key={item.seq} value={item.seq}>
              {item.title}
            </MenuItem>
          ))}
        </TextField>

        <Stack spacing={2} sx={{ minWidth: 0 }}>
          {!current && <LoadState loading={chapter.loading || !chapter.error} error={chapter.error} data={null} onRetry={chapter.reload} />}
          {current && (
            <>
              {seq === 1 && info.introMd && (
                <Card sx={{ p: { xs: 2, sm: 3 }, bgcolor: tokens.surfaceSoft, boxShadow: 'none' }}>
                  <MarkdownView source={info.introMd} />
                </Card>
              )}
              <Card sx={{ p: { xs: 2, sm: 3 } }}>
                <Typography variant="h6" component="h2" sx={{ mb: 1.5, fontWeight: 800 }}>
                  {current.title}
                </Typography>
                <MarkdownView source={current.bodyMd} />
              </Card>
              {current.questions.map((question) => (
                <QuestionCard
                  key={question.id}
                  question={question}
                  subscribed={info.subscribed}
                  onSubmitted={refresh}
                  onMemo={openMemo}
                />
              ))}
              <Stack direction="row" sx={{ justifyContent: 'space-between', pt: 1 }}>
                <Button startIcon={<ChevronLeftRounded />} onClick={() => goChapter(seq - 1)} disabled={!current.hasPrev}>
                  이전 챕터
                </Button>
                <Button endIcon={<ChevronRightRounded />} onClick={() => goChapter(seq + 1)} disabled={!current.hasNext}>
                  다음 챕터
                </Button>
              </Stack>
            </>
          )}
        </Stack>
      </Box>

      <Dialog open={confirmLeave} onClose={busy ? undefined : () => setConfirmLeave(false)}>
        <DialogTitle>구독 취소</DialogTitle>
        <DialogContent>
          <DialogContentText>학습 진도와 이 문제집에서 푼 기록(답안·채점 결과·메모)이 모두 삭제됩니다.</DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button color="inherit" onClick={() => setConfirmLeave(false)} disabled={busy}>
            유지
          </Button>
          <Button variant="contained" color="error" onClick={unsubscribe} disabled={busy}>
            구독 취소
          </Button>
        </DialogActions>
      </Dialog>

      {grading && <GradingDialog bookId={bookId} onClose={() => setGrading(false)} onGraded={refresh} />}
      {memoOpen && info.subscribed && (
        <MemoDrawer
          bookId={bookId}
          chapter={current ? { seq: current.seq, title: current.title } : null}
          question={memoQuestion}
          onClearQuestion={() => setMemoQuestion(null)}
          onClose={() => setMemoOpen(false)}
          onChanged={book.reload}
        />
      )}
    </>
  )
}
