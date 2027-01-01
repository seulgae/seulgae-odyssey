import { useCallback } from 'react'
import ArrowBackRounded from '@mui/icons-material/ArrowBackRounded'
import MenuBookOutlined from '@mui/icons-material/MenuBookOutlined'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Chip from '@mui/material/Chip'
import ListItemButton from '@mui/material/ListItemButton'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { Link, useParams } from 'react-router-dom'
import ReactMarkdown from 'react-markdown'
import remarkGfm from 'remark-gfm'
import { apiGet } from '../api/client.js'
import { useAuth } from '../auth/authContext.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import useMemberData from '../hooks/useMemberData.js'

const POSTS_API = '/api/v1/research/posts'
const INDEX = '/research'
const fetchPosts = () => apiGet(POSTS_API)
const statuses = { done: '정리 완료', draft: '정리 중', unused: '사용 안 함' }

function PostMeta({ post }) {
  return (
    <Stack direction="row" spacing={1} useFlexGap sx={{ flexWrap: 'wrap', alignItems: 'center' }}>
      <Chip size="small" variant="outlined" label={statuses[post.status] ?? post.status} />
      {post.category && <Typography variant="caption" color="text.secondary">{post.category}</Typography>}
    </Stack>
  )
}

function ResearchLink({ href, children }) {
  if (href?.startsWith('/posts/')) return <Link to={`${INDEX}${href.slice('/posts'.length)}`}>{children}</Link>
  return <a href={href}>{children}</a>
}

function ResearchList() {
  const result = useMemberData(fetchPosts, null)
  const posts = result.data
  return (
    <>
      <PageHeader title="기술 연구소" icon={MenuBookOutlined} description={posts ? `글 ${posts.length}개` : undefined} />
      <LoadState {...result} onRetry={result.reload} />
      {posts?.length === 0 && <EmptyState title="조회할 글이 없어요" icon={MenuBookOutlined} />}
      {!!posts?.length && (
        <Card component="section" aria-label="기술 연구소 글 목록">
          {posts.map((post, index) => (
            <ListItemButton
              key={post.slug}
              component={Link}
              to={`${INDEX}/${encodeURIComponent(post.slug)}`}
              divider={index < posts.length - 1}
              sx={{ py: 1.5, px: { xs: 2, sm: 3 } }}
            >
              <Stack spacing={0.6} sx={{ minWidth: 0 }}>
                <Typography component="h2" variant="subtitle1" fontWeight={700}>{post.title}</Typography>
                {post.summary && <Typography variant="body2" color="text.secondary">{post.summary}</Typography>}
                <PostMeta post={post} />
              </Stack>
            </ListItemButton>
          ))}
        </Card>
      )}
    </>
  )
}

function ResearchDetail({ slug }) {
  const load = useCallback(() => apiGet(`${POSTS_API}/${encodeURIComponent(slug)}`), [slug])
  const result = useMemberData(load, null)
  const post = result.data
  return (
    <>
      <Button component={Link} to={INDEX} startIcon={<ArrowBackRounded />} sx={{ mb: 1.5 }}>글 목록</Button>
      <LoadState {...result} onRetry={result.reload} />
      {post && (
        <Card component="article" sx={{ p: { xs: 2.5, sm: 4 } }}>
          <Stack spacing={1.25} sx={{ mb: 3 }}>
            <Typography component="h1" variant="h5" sx={{ overflowWrap: 'anywhere' }}>{post.title}</Typography>
            {post.summary && <Typography color="text.secondary">{post.summary}</Typography>}
            <PostMeta post={post} />
          </Stack>
          <Box sx={{
            lineHeight: 1.75,
            overflowWrap: 'anywhere',
            '& pre': { p: 2, bgcolor: 'action.hover', borderRadius: 1, overflowX: 'auto', overflowWrap: 'normal' },
            '& img': { maxWidth: '100%' },
            '& table': { display: 'block', overflowX: 'auto', borderCollapse: 'collapse' },
            '& th, & td': { border: '1px solid', borderColor: 'divider', p: 1 },
          }}>
            <ReactMarkdown remarkPlugins={[remarkGfm]} components={{ a: ResearchLink }}>
              {post.bodyMd}
            </ReactMarkdown>
          </Box>
        </Card>
      )}
    </>
  )
}

/** 오디세이 로그인으로 기술 연구소의 목록과 글 본문을 조회한다. */
export default function ResearchPage() {
  const { slug } = useParams()
  const { isMember, openLogin } = useAuth()
  if (!isMember) {
    return (
      <>
        <PageHeader title="기술 연구소" icon={MenuBookOutlined} />
        <EmptyState icon={MenuBookOutlined} title="로그인하고 글을 확인하세요"
          action={<Button variant="contained" onClick={openLogin}>로그인</Button>} />
      </>
    )
  }
  return slug ? <ResearchDetail key={slug} slug={slug} /> : <ResearchList />
}
