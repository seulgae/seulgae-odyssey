import { useCallback, useState } from 'react'
import ArrowBackRounded from '@mui/icons-material/ArrowBackRounded'
import AssignmentLateOutlined from '@mui/icons-material/AssignmentLateOutlined'
import AutoAwesomeOutlined from '@mui/icons-material/AutoAwesomeOutlined'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Chip from '@mui/material/Chip'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { Link, useParams } from 'react-router-dom'
import { fetchWrongNotes, saveWrongNote } from '../api/odyssey.js'
import { tokens } from '../app/theme.js'
import { useAuth } from '../auth/authContext.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import WrongNoteSupplementDialog from '../features/book/WrongNoteSupplementDialog.jsx'
import useMemberData from '../hooks/useMemberData.js'

const WRONG_BG = tokens.dangerSoft
const RIGHT_BG = tokens.successSoft

/**
 * 제목이 있는 한 칸.
 * @param {object} props
 * @param {string} props.title 제목
 * @param {import('react').ReactNode} props.children 내용
 */
function Field({ title, children }) {
  return (
    <Box>
      <Typography variant="caption" color="text.secondary" sx={{ fontWeight: 700 }}>{title}</Typography>
      {children}
    </Box>
  )
}

/**
 * 틀린 문제 한 장: 문제·내 답·정답·해설·피드백·관련 메모 → 내 오답 노트 → AI 보완.
 * @param {object} props
 * @param {number} props.bookId 책 ID
 * @param {object} props.item 오답 문제
 * @param {object[]} props.memos 이 문제·챕터와 관련된 메모
 * @param {(view: object) => void} props.onSaved 저장한 뒤 (오답 노트 화면 전체)
 */
function WrongItemCard({ bookId, item, memos, onSaved }) {
  const [note, setNote] = useState(item.note ?? '')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const choice = item.type === 'CHOICE'

  const save = async () => {
    setBusy(true)
    setError('')
    try {
      onSaved(await saveWrongNote(bookId, item.questionId, note))
    } catch (problem) {
      setError(problem.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <Card component="article" aria-label={`${item.questionSeq}번 문제 오답`} sx={{ p: { xs: 2, sm: 2.5 } }}>
      <Stack direction="row" useFlexGap sx={{ gap: 0.75, flexWrap: 'wrap', alignItems: 'center', mb: 1 }}>
        <Chip size="small" label={choice ? '객관식' : '서술형'} variant="outlined" />
        <Typography variant="caption" color="text.secondary">
          {item.chapterSeq != null && `${item.chapterSeq}장 ${item.chapterTitle} · `}{item.questionSeq}번
        </Typography>
        {item.resolved ? <Chip size="small" color="success" label="다시 풀어 맞힘" />
          : <Chip size="small" color="error" label={choice ? '오답' : `${item.score}점`} />}
      </Stack>
      <Typography sx={{ fontWeight: 700, whiteSpace: 'pre-line', mb: 1.5 }}>{item.question}</Typography>

      <Stack spacing={1.25}>
        {choice ? (
          <Stack spacing={0.5}>
            {item.options.map((option, index) => {
              const no = index + 1
              const mine = no === item.myChoiceNo
              const answer = no === item.answerNo
              return (
                <Box key={option} sx={{
                  px: 1.25, py: 0.75, borderRadius: 1, typography: 'body2',
                  bgcolor: answer ? RIGHT_BG : mine ? WRONG_BG : 'transparent',
                  color: mine && !answer ? 'error.dark' : 'text.primary',
                  fontWeight: answer || mine ? 700 : 400,
                }}>
                  {no}) {option}{answer && ' ✅ 정답'}{mine && !answer && ' ❌ 내 답'}
                </Box>
              )
            })}
          </Stack>
        ) : (
          <>
            <Field title="내 답">
              <Box sx={{ bgcolor: WRONG_BG, color: 'error.dark', p: 1.25, borderRadius: 1, typography: 'body2', whiteSpace: 'pre-line' }}>
                {item.myAnswerText || '(없음)'}
              </Box>
            </Field>
            {item.modelAnswer && (
              <Field title="모범답안">
                <Box sx={{ bgcolor: RIGHT_BG, p: 1.25, borderRadius: 1, typography: 'body2', whiteSpace: 'pre-line' }}>
                  {item.modelAnswer}
                </Box>
              </Field>
            )}
            {item.criteria.length > 0 && (
              <Field title="채점 기준">
                <Box component="ul" sx={{ m: 0, pl: 2.5, typography: 'body2' }}>
                  {item.criteria.map((c) => <li key={c}>{c}</li>)}
                </Box>
              </Field>
            )}
          </>
        )}
        {item.explanation && (
          <Field title="해설"><Typography variant="body2" sx={{ whiteSpace: 'pre-line' }}>{item.explanation}</Typography></Field>
        )}
        {item.feedback && (
          <Field title="채점 피드백"><Typography variant="body2" sx={{ whiteSpace: 'pre-line' }}>{item.feedback}</Typography></Field>
        )}
        {memos.length > 0 && (
          <Field title="관련 메모">
            <Stack spacing={0.5}>
              {memos.map((m) => (
                <Typography key={m.id} variant="body2" sx={{ whiteSpace: 'pre-line' }}>📝 {m.content}</Typography>
              ))}
            </Stack>
          </Field>
        )}

        <Box sx={{ borderTop: `1px solid ${tokens.line}`, pt: 1.5 }}>
          <Typography variant="subtitle2" color="error.dark" sx={{ fontWeight: 800, mb: 0.75 }}>내 오답 노트</Typography>
          {error && <Alert severity="error" sx={{ mb: 1 }}>{error}</Alert>}
          <TextField multiline minRows={3} maxRows={12} fullWidth value={note}
            placeholder="왜 틀렸는지, 맞는 개념은 무엇인지, 다음에 헷갈리지 않으려면 무엇을 기억할지 적어 보세요"
            onChange={(event) => setNote(event.target.value)} />
          <Stack direction="row" sx={{ mt: 1, justifyContent: 'flex-end' }}>
            <Button size="small" variant="contained" onClick={save} disabled={busy || note === (item.note ?? '')}>
              노트 저장
            </Button>
          </Stack>
        </Box>

        {item.aiSupplement && (
          <Box sx={{ bgcolor: tokens.surfaceSoft, p: 1.5, borderRadius: 1 }}>
            <Stack direction="row" sx={{ alignItems: 'center', gap: 0.75, mb: 0.75 }}>
              <AutoAwesomeOutlined fontSize="small" color="primary" />
              <Typography variant="subtitle2" sx={{ fontWeight: 800 }}>AI 보완</Typography>
              {item.needsSupplement && <Chip size="small" color="warning" label="노트를 고쳐서 다시 보완 필요" />}
            </Stack>
            <Typography variant="body2" sx={{ whiteSpace: 'pre-line' }}>{item.aiSupplement}</Typography>
          </Box>
        )}
      </Stack>
    </Card>
  )
}

/**
 * 문제집 오답 노트: 틀린 문제와 메모를 한눈에 보고, 문제마다 오답 노트를 쓰고, AI 에게 보완받는다.
 * @author seulgae
 * @version 1.0, 문제집 오답 노트
 * @see "StudyCard"
 */
export default function WrongNotesPage() {
  const { bookId } = useParams()
  const { openLogin } = useAuth()
  const load = useCallback(() => fetchWrongNotes(bookId), [bookId])
  const { data, error, loading, reload, isGuest } = useMemberData(load, null)
  const [view, setView] = useState(null)
  const [supplementing, setSupplementing] = useState(false)
  // 저장으로 받은 최신 화면이 있으면 그것을, 없으면 불러온 화면을 쓴다
  const current = view?.bookId === data?.bookId && view ? view : data

  const relatedMemos = (item) => current.memos.filter((m) => m.questionId === item.questionId
    || (m.questionId == null && m.chapterSeq != null && m.chapterSeq === item.chapterSeq))

  return (
    <>
      <Button component={Link} to={`/books/${bookId}`} startIcon={<ArrowBackRounded />} sx={{ mb: 1 }}>
        문제집으로
      </Button>
      {!current && <LoadState data={data} error={error} loading={loading} onRetry={reload} />}
      {!current && isGuest && (
        <Card>
          <EmptyState icon={AssignmentLateOutlined} title="로그인하면 오답 노트를 볼 수 있어요"
            action={<Button onClick={openLogin}>로그인</Button>} />
        </Card>
      )}
      {current && (
        <>
          <Stack direction={{ xs: 'column', sm: 'row' }} sx={{ gap: 1.5, alignItems: { sm: 'center' }, mb: 2 }}>
            <Box sx={{ flex: 1, minWidth: 0 }}>
              <Typography variant="h5" component="h1" color="error.dark" sx={{ fontWeight: 800 }}>오답 노트</Typography>
              <Typography variant="body2" color="text.secondary" sx={{ overflowWrap: 'anywhere' }}>
                {current.bookTitle} · 틀린 문제 {current.wrongCount}개 · 메모 {current.memos.length}개
                {current.pendingSupplementCount > 0 && ` · AI 보완 대기 ${current.pendingSupplementCount}개`}
              </Typography>
            </Box>
            <Button variant="contained" startIcon={<AutoAwesomeOutlined />} onClick={() => setSupplementing(true)}
              disabled={current.wrongCount === 0}>
              AI 에게 보완받기
            </Button>
          </Stack>

          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: 'minmax(0, 1fr) 320px' }, gap: 2, alignItems: 'start' }}>
            <Stack spacing={2} sx={{ minWidth: 0 }}>
              {current.items.length === 0 && (
                <Card>
                  <EmptyState icon={AssignmentLateOutlined} title="틀린 문제가 없어요"
                    description="객관식 오답과 60점 미만 서술형이 여기에 모여요. 서술형은 AI 채점을 받아야 나타나요." />
                </Card>
              )}
              {current.items.map((item) => (
                <WrongItemCard key={`${item.questionId}-${item.note ?? ''}`} bookId={current.bookId} item={item}
                  memos={relatedMemos(item)} onSaved={setView} />
              ))}
            </Stack>

            <Card component="aside" aria-label="메모 한눈에 보기"
              sx={{ p: 2, position: { md: 'sticky' }, top: { md: tokens.headerHeight + 16 }, maxHeight: { md: '80vh' }, overflowY: 'auto' }}>
              <Typography variant="subtitle1" sx={{ fontWeight: 800, mb: 1 }}>메모 {current.memos.length}</Typography>
              {current.memos.length === 0 && (
                <Typography variant="body2" color="text.secondary">문제를 풀며 남긴 메모가 여기에 모여요.</Typography>
              )}
              <Stack spacing={1.25}>
                {current.memos.map((m) => (
                  <Box key={m.id} sx={{ borderLeft: `3px solid ${tokens.line}`, pl: 1.25 }}>
                    <Typography variant="caption" color="text.secondary">
                      {[m.chapterSeq != null && `${m.chapterSeq}장 ${m.chapterTitle ?? ''}`, m.questionSeq != null && `${m.questionSeq}번`]
                        .filter(Boolean).join(' · ') || '책 전체'}
                    </Typography>
                    <Typography variant="body2" sx={{ whiteSpace: 'pre-line' }}>{m.content}</Typography>
                    {m.explanation && (
                      <Typography variant="body2" color="text.secondary" sx={{ whiteSpace: 'pre-line', mt: 0.5 }}>
                        ↳ {m.explanation}
                      </Typography>
                    )}
                  </Box>
                ))}
              </Stack>
            </Card>
          </Box>

          {supplementing && (
            <WrongNoteSupplementDialog bookId={current.bookId} pendingCount={current.pendingSupplementCount}
              onClose={() => setSupplementing(false)} onApplied={() => {
                setView(null)
                reload()
              }} />
          )}
        </>
      )}
    </>
  )
}
