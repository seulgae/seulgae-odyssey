import { useState } from 'react'
import MenuBookOutlined from '@mui/icons-material/MenuBookOutlined'
import Button from '@mui/material/Button'
import Stack from '@mui/material/Stack'
import { NavLink, Route, Routes, useLocation, useParams } from 'react-router-dom'
import { apiGet } from '../api/client.js'
import { useAuth } from '../auth/authContext.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import HomePage from '../features/research/pages/HomePage.jsx'
import NotFoundPage from '../features/research/pages/NotFoundPage.jsx'
import PostPage from '../features/research/pages/PostPage.jsx'
import SearchPage from '../features/research/pages/SearchPage.jsx'
import WritePage from '../features/research/pages/WritePage.jsx'
import SolvePage from '../features/research/pages/study/SolvePage.jsx'
import StudyHomePage from '../features/research/pages/study/StudyHomePage.jsx'
import StudySetPage from '../features/research/pages/study/StudySetPage.jsx'
import WrongNotePage from '../features/research/pages/study/WrongNotePage.jsx'
import useMemberData from '../hooks/useMemberData.js'
import '../features/research/styles/base.css'

const index = '/research'
const library = index + '/library'
const checkAccess = () => apiGet('/api/v1/research/lab/access').then(() => true)

function PostRoute() {
  const { slug } = useParams()
  return <PostPage key={slug} />
}

function EditRoute() {
  const { slug } = useParams()
  return <WritePage key={slug ?? 'new'} />
}

function SolveRoute() {
  const { search } = useLocation()
  return <SolvePage key={search} />
}

/** 연구소의 취업 준비 글·필기·학습실을 오디세이 메뉴에서 제공한다. */
export default function ResearchPage() {
  const { member, isMember, openLogin } = useAuth()
  const embedded = navigator.userAgent.endsWith(' OdysseyAndroid')
  if (!isMember) {
    return (
      <>
        {!embedded && <PageHeader title="취업 준비" icon={MenuBookOutlined} />}
        <EmptyState icon={MenuBookOutlined} title="로그인하고 글을 확인하세요"
          action={<Button variant="contained" onClick={openLogin}>로그인</Button>} />
      </>
    )
  }

  return <ResearchLibrary key={member.memberId} embedded={embedded} />
}

function ResearchLibrary({ embedded }) {
  const [dark, setDark] = useState(false)
  const access = useMemberData(checkAccess, null)
  if (!access.data) {
    return (
      <>
        {!embedded && <PageHeader title="취업 준비" icon={MenuBookOutlined} />}
        {access.error?.status === 403
          ? <EmptyState icon={MenuBookOutlined} title="이 계정에 연결된 취업 준비 자료가 없어요" />
          : <LoadState {...access} onRetry={access.reload} />}
      </>
    )
  }

  return (
    <>
      <div className="research-navigation">
        {!embedded && <PageHeader title="취업 준비" icon={MenuBookOutlined} />}
        <Stack component="nav" direction="row" spacing={.5} useFlexGap
          aria-label="취업 준비 메뉴" sx={{ flexWrap: 'wrap', mb: 2, '& a[aria-current="page"]': { bgcolor: 'action.selected' } }}>
          <Button component={NavLink} to={index} end>전체 글</Button>
          <Button component={NavLink} to={library + '/done'}>정리 완료</Button>
          <Button component={NavLink} to={library + '/drafts'}>정리 중</Button>
          <Button component={NavLink} to={library + '/unused'}>사용 안 함</Button>
          <Button component={NavLink} to={library + '/search'}>검색</Button>
          <Button component={NavLink} to={library + '/study'}>학습실</Button>
          <Button component={NavLink} to={library + '/write'}>글쓰기</Button>
          <Button aria-pressed={dark} onClick={() => setDark(!dark)}>어두운 테마</Button>
        </Stack>
      </div>
      <div id="research-library" className="research-library" data-theme={dark ? 'dark' : 'light'} data-embedded={embedded || undefined}>
        <Routes>
          <Route index element={<HomePage key="all" />} />
          <Route path="library/done" element={<HomePage key="done" status="done" />} />
          <Route path="library/drafts" element={<HomePage key="draft" status="draft" />} />
          <Route path="library/unused" element={<HomePage key="unused" status="unused" />} />
          <Route path="library/search" element={<SearchPage />} />
          <Route path="library/write" element={<EditRoute />} />
          <Route path="library/write/:slug" element={<EditRoute />} />
          <Route path="library/study" element={<StudyHomePage />} />
          <Route path="library/study/solve" element={<SolveRoute />} />
          <Route path="library/study/wrong" element={<WrongNotePage />} />
          <Route path="library/study/posts/:slug" element={<StudySetPage />} />
          <Route path=":slug" element={<PostRoute />} />
          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </div>
    </>
  )
}
