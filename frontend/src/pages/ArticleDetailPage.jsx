import { useCallback, useState } from 'react'
import ArrowBackRounded from '@mui/icons-material/ArrowBackRounded'
import CloseRounded from '@mui/icons-material/CloseRounded'
import DeleteOutlineRounded from '@mui/icons-material/DeleteOutlineRounded'
import ForumOutlined from '@mui/icons-material/ForumOutlined'
import NewspaperOutlined from '@mui/icons-material/NewspaperOutlined'
import OpenInNewRounded from '@mui/icons-material/OpenInNewRounded'
import SendRounded from '@mui/icons-material/SendRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Chip from '@mui/material/Chip'
import IconButton from '@mui/material/IconButton'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { Link, useNavigate, useParams } from 'react-router-dom'
import {
  addArticleAiReply, addArticleMessage, deleteArticle, deleteArticleMessage, fetchArticle, saveArticleComment,
} from '../api/odyssey.js'
import { tokens } from '../app/theme.js'
import { useAuth } from '../auth/authContext.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import DiscussionReplyDialog from '../features/article/DiscussionReplyDialog.jsx'
import useMemberData from '../hooks/useMemberData.js'

// AI 토론 답변 JSON({"reply": ...})을 "내 생각" 칸에 붙여넣었는지
const AI_REPLY_JSON = /^\s*(```(?:json)?\s*)?\{[\s\S]*"reply"\s*:/

/**
 * 토론 메시지 한 건 (나: 오른쪽, AI: 왼쪽 말풍선). 이름 옆 X 로 지운다.
 * @param {object} props
 * @param {{ role: string, content: string, createdAt: string }} props.message 메시지
 * @param {boolean} props.disabled 진행 중
 * @param {() => void} props.onDelete 지우기
 */
function Bubble({ message, disabled, onDelete }) {
  const mine = message.role === 'ME'
  return (
    <Stack sx={{ alignItems: mine ? 'flex-end' : 'flex-start' }}>
      <Stack direction="row" sx={{ alignItems: 'center', gap: 0.25, px: 0.5 }}>
        <Typography variant="caption" color="text.secondary">
          {mine ? '나' : 'AI'} · {message.createdAt.slice(0, 16).replace('T', ' ')}
        </Typography>
        <IconButton size="small" aria-label="메시지 삭제" disabled={disabled} onClick={onDelete} sx={{ p: 0.25 }}>
          <CloseRounded sx={{ fontSize: 14 }} />
        </IconButton>
      </Stack>
      <Box sx={{
        maxWidth: { xs: '92%', sm: '80%' }, px: 1.75, py: 1.25, borderRadius: 2, whiteSpace: 'pre-line',
        overflowWrap: 'anywhere', typography: 'body2',
        bgcolor: mine ? 'primary.main' : tokens.surfaceSoft, color: mine ? 'primary.contrastText' : 'text.primary',
      }}>
        {message.content}
      </Box>
    </Stack>
  )
}

/**
 * 스크랩한 기사 상세: 기사 정보, 내 코멘트, AI 와의 토론.
 * 토론은 내 생각을 남기고 → "AI 와 토론하기" 로 프롬프트 복사·결과 붙여넣기를 되풀이한다.
 * @author seulgae
 * @version 1.1, 토론 메시지 삭제·AI 답변 오입력 안내
 * @see "ArticlesPage"
 */
export default function ArticleDetailPage() {
  const { articleId } = useParams()
  const { openLogin } = useAuth()
  const load = useCallback(() => fetchArticle(articleId), [articleId])
  const { data, error, loading, reload, isGuest } = useMemberData(load, null)

  return (
    <>
      <Button component={Link} to="/articles" startIcon={<ArrowBackRounded />} sx={{ mb: 1 }}>
        업계 기사 목록
      </Button>
      {!data && <LoadState data={data} error={error} loading={loading} onRetry={reload} />}
      {!data && isGuest && (
        <Card>
          <EmptyState icon={NewspaperOutlined} title="로그인하면 스크랩한 기사를 볼 수 있어요"
            action={<Button onClick={openLogin}>로그인</Button>} />
        </Card>
      )}
      {data && <ArticleDetail key={data.id} initial={data} />}
    </>
  )
}

/**
 * 불러온 기사 상세를 보여 주고 고친다. 서버가 돌려준 최신 상세로 화면을 바꾼다.
 * @param {object} props
 * @param {object} props.initial 처음 불러온 상세
 */
function ArticleDetail({ initial }) {
  const navigate = useNavigate()
  const [article, setArticle] = useState(initial)
  const [comment, setComment] = useState(initial.myComment ?? '')
  const [message, setMessage] = useState('')
  const [replying, setReplying] = useState(false)
  const [busy, setBusy] = useState(false)
  const [actionError, setActionError] = useState('')
  const [savedComment, setSavedComment] = useState(false)

  /**
   * 요청을 보내고, 돌려받은 상세로 화면을 바꾼다. 실패하면 오류를 보여 준다.
   * @param {() => Promise<object|void>} action 요청
   */
  const change = async (action) => {
    setBusy(true)
    setActionError('')
    try {
      const next = await action()
      if (next) setArticle(next)
      return true
    } catch (problem) {
      setActionError(problem.message)
      return false
    } finally {
      setBusy(false)
    }
  }

  const saveComment = async () => {
    if (await change(() => saveArticleComment(article.id, comment))) setSavedComment(true)
  }

  const send = async () => {
    // AI 답변 JSON 을 잘못 붙여넣었으면 AI 답변으로 붙일지 묻는다
    const asAiReply = AI_REPLY_JSON.test(message)
      && window.confirm('AI 답변(JSON)처럼 보여요. 내 생각이 아니라 AI 답변으로 붙일까요?')
    const action = asAiReply ? () => addArticleAiReply(article.id, message) : () => addArticleMessage(article.id, message)
    if (await change(action)) setMessage('')
  }

  const removeMessage = (messageId) => {
    if (!window.confirm('이 메시지를 삭제할까요? 다음 AI 답변 프롬프트에서도 빠져요.')) return
    void change(() => deleteArticleMessage(article.id, messageId))
  }

  const remove = async () => {
    if (!window.confirm('이 기사와 토론을 모두 삭제할까요? 되돌릴 수 없습니다.')) return
    if (await change(() => deleteArticle(article.id))) navigate('/articles', { replace: true })
  }

  const hasAiReply = article.messages.some((m) => m.role === 'AI')

  return (
    <>
      <Stack spacing={2}>
        {actionError && <Alert severity="error">{actionError}</Alert>}

        <Card component="section" aria-label="기사 정보" sx={{ p: { xs: 2, sm: 3 } }}>
          <Typography variant="h6" component="h1" sx={{ fontWeight: 800, overflowWrap: 'anywhere' }}>
            {article.title}
          </Typography>
          <Typography variant="caption" color="text.secondary" component="div" sx={{ mt: 0.5 }}>
            {[article.source, article.publishedOn, `${article.createdAt.slice(0, 10)} 스크랩`].filter(Boolean).join(' · ')}
          </Typography>
          <Stack direction="row" useFlexGap sx={{ mt: 1, gap: 0.5, flexWrap: 'wrap' }}>
            {article.tags.map((tag) => <Chip key={tag} size="small" variant="outlined" label={tag} />)}
          </Stack>
          {article.summary && (
            <Typography variant="body2" sx={{ mt: 1.5, whiteSpace: 'pre-line' }}>{article.summary}</Typography>
          )}
          {article.whyItMatters && (
            <Typography variant="body2" color="primary.dark" sx={{ mt: 1 }}>💡 {article.whyItMatters}</Typography>
          )}
          <Stack direction="row" sx={{ mt: 2, gap: 1, justifyContent: 'space-between', flexWrap: 'wrap' }}>
            <Button variant="outlined" size="small" href={article.url} target="_blank" rel="noopener noreferrer"
              endIcon={<OpenInNewRounded />}>
              원문 읽기
            </Button>
            <Button color="error" size="small" startIcon={<DeleteOutlineRounded />} onClick={remove} disabled={busy}>
              삭제
            </Button>
          </Stack>
        </Card>

        <Card component="section" aria-label="내 코멘트" sx={{ p: { xs: 2, sm: 3 } }}>
          <Typography variant="subtitle1" sx={{ fontWeight: 700, mb: 1 }}>내 코멘트</Typography>
          <TextField multiline minRows={3} maxRows={12} fullWidth value={comment}
            placeholder="이 기사를 읽고 든 생각, 내 준비 상황과 연결되는 점, 동의하지 않는 부분 등을 자유롭게 적어 보세요"
            onChange={(event) => {
              setComment(event.target.value)
              setSavedComment(false)
            }} />
          <Stack direction="row" sx={{ mt: 1, gap: 1, alignItems: 'center', justifyContent: 'flex-end' }}>
            {savedComment && <Typography variant="caption" color="text.secondary">저장했어요</Typography>}
            <Button variant="contained" size="small" onClick={saveComment}
              disabled={busy || comment === (article.myComment ?? '')}>
              코멘트 저장
            </Button>
          </Stack>
        </Card>

        <Card component="section" aria-label="AI 와 토론" sx={{ p: { xs: 2, sm: 3 } }}>
          <Stack direction="row" sx={{ alignItems: 'center', justifyContent: 'space-between', mb: 1.5, gap: 1 }}>
            <Typography variant="subtitle1" sx={{ fontWeight: 700 }}>AI 와 토론</Typography>
            <Button variant="outlined" size="small" startIcon={<ForumOutlined />} onClick={() => setReplying(true)}
              disabled={busy}>
              {hasAiReply ? 'AI 답변 받기' : '논점 5가지 받기'}
            </Button>
          </Stack>
          {article.messages.length === 0 && (
            <Typography variant="body2" color="text.secondary">
              코멘트를 저장한 뒤 "논점 5가지 받기" 를 누르면, AI 가 기사를 원문과 대조하고 논점을 정리해 의견을 줘요.
              그다음 아래에 내 생각을 남기고 AI 답변을 받으며 토론을 이어 가요.
            </Typography>
          )}
          <Stack spacing={1.5}>
            {article.messages.map((m) => (
              <Bubble key={m.id} message={m} disabled={busy} onDelete={() => removeMessage(m.id)} />
            ))}
          </Stack>
          <Stack direction="row" sx={{ mt: 2, gap: 1, alignItems: 'flex-end' }}>
            <TextField multiline minRows={1} maxRows={8} fullWidth size="small" value={message}
              placeholder="내 생각 남기기 (예: 나는 이 부분이 다르게 보여. 왜냐하면…)"
              onChange={(event) => setMessage(event.target.value)} />
            <Button variant="contained" onClick={send} disabled={busy || !message.trim()} aria-label="내 생각 남기기"
              sx={{ minWidth: 0, px: 1.5 }}>
              <SendRounded fontSize="small" />
            </Button>
          </Stack>
        </Card>
      </Stack>
      {replying && (
        <DiscussionReplyDialog articleId={article.id} first={!hasAiReply} onClose={() => setReplying(false)}
          onSaved={(next) => {
            setArticle(next)
            setReplying(false)
          }} />
      )}
    </>
  )
}
