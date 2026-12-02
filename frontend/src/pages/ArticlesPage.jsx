import { useState } from 'react'
import NewspaperOutlined from '@mui/icons-material/NewspaperOutlined'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import CardActionArea from '@mui/material/CardActionArea'
import Chip from '@mui/material/Chip'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { Link, useNavigate } from 'react-router-dom'
import { fetchArticles } from '../api/odyssey.js'
import { useAuth } from '../auth/authContext.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import FindArticlesDialog from '../features/article/FindArticlesDialog.jsx'
import useMemberData from '../hooks/useMemberData.js'

const EMPTY_ARTICLES = []

/**
 * 업계 기사 스크랩 목록. "AI로 기사 찾기" 로 후보 5건을 받아 하나를 골라 담고,
 * 기사를 눌러 내 코멘트를 쓰고 AI 와 토론한다.
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see "ArticleDetailPage"
 */
export default function ArticlesPage() {
  const { data, error, loading, reload, isGuest } = useMemberData(fetchArticles, EMPTY_ARTICLES)
  const { requireLogin } = useAuth()
  const navigate = useNavigate()
  const [finding, setFinding] = useState(false)
  const items = data ?? EMPTY_ARTICLES

  const openFind = () => requireLogin() && setFinding(true)

  return (
    <>
      <PageHeader icon={NewspaperOutlined} title="업계 기사" addLabel="AI로 기사 찾기" onAdd={openFind}
        description="Java·Spring·AI 백엔드 시장 기사를 하나씩 담고, 내 생각을 적고 AI 와 토론해요" />
      {finding && (
        <FindArticlesDialog onClose={() => setFinding(false)} onPicked={(article) => {
          setFinding(false)
          navigate(`/articles/${article.id}`)
        }} />
      )}

      <LoadState data={data} error={error} loading={loading} onRetry={reload} />
      {data && items.length === 0 && (
        <Card>
          <EmptyState icon={NewspaperOutlined}
            title={isGuest ? '로그인하면 스크랩한 기사를 볼 수 있어요' : '아직 스크랩한 기사가 없어요'}
            description={isGuest ? null : 'AI 가 찾아 준 기사 5건 중 하나를 골라 담아 보세요.'}
            action={isGuest ? null : <Button variant="contained" onClick={openFind}>AI로 기사 찾기</Button>} />
        </Card>
      )}
      <Stack spacing={1.25}>
        {items.map((a) => (
          <Card key={a.id}>
            <CardActionArea component={Link} to={`/articles/${a.id}`} sx={{ p: 2 }}>
              <Typography sx={{ fontWeight: 700, overflowWrap: 'anywhere' }}>{a.title}</Typography>
              <Typography variant="caption" color="text.secondary" component="div">
                {[a.source, a.publishedOn, `${a.createdAt.slice(0, 10)} 스크랩`].filter(Boolean).join(' · ')}
              </Typography>
              {a.myComment ? (
                <Typography variant="body2" sx={{ mt: 1, whiteSpace: 'pre-line',
                  display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical', overflow: 'hidden' }}>
                  💬 {a.myComment}
                </Typography>
              ) : (
                <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>아직 내 코멘트가 없어요</Typography>
              )}
              <Stack direction="row" useFlexGap sx={{ mt: 1, gap: 0.5, flexWrap: 'wrap', alignItems: 'center' }}>
                {a.tags.map((tag) => <Chip key={tag} size="small" variant="outlined" label={tag} />)}
                <Box sx={{ flex: 1 }} />
                <Typography variant="caption" color="text.secondary">토론 {a.messageCount}</Typography>
              </Stack>
            </CardActionArea>
          </Card>
        ))}
      </Stack>
    </>
  )
}
