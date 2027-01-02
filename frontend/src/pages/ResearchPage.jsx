import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import DarkModeOutlined from '@mui/icons-material/DarkModeOutlined'
import LightModeOutlined from '@mui/icons-material/LightModeOutlined'
import MenuBookOutlined from '@mui/icons-material/MenuBookOutlined'
import Button from '@mui/material/Button'
import IconButton from '@mui/material/IconButton'
import Stack from '@mui/material/Stack'
import Tooltip from '@mui/material/Tooltip'
import { NavLink, Route, Routes, useParams } from 'react-router-dom'
import { useAuth } from '../auth/authContext.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import HomePage from '../features/research/pages/HomePage.jsx'
import NotFoundPage from '../features/research/pages/NotFoundPage.jsx'
import PostPage from '../features/research/pages/PostPage.jsx'
import SearchPage from '../features/research/pages/SearchPage.jsx'
import WritePage from '../features/research/pages/WritePage.jsx'
import { downloadResearch, offlineInfo, researchAccess, uploadResearch } from '../features/research/api/client.js'
import { isAndroid, localResearchActive, offlineAvailable, OFFLINE_CHANGED, packagedAndroid, readSnapshot } from '../offline/storage.js'
import useMemberData from '../hooks/useMemberData.js'
import '../features/research/styles/base.css'

const index = '/research'
const library = index + '/library'

function PostRoute() {
  const { slug } = useParams()
  return <PostPage key={slug} />
}

function EditRoute() {
  const { slug } = useParams()
  return <WritePage key={slug ?? 'new'} />
}

/** 연구소의 취업 준비 글과 필기를 오디세이 메뉴에서 제공한다. */
export default function ResearchPage() {
  const { member, isMember, openLogin, offline } = useAuth()
  const embedded = navigator.userAgent.endsWith(' OdysseyAndroid')
  if (!isMember) {
    return (
      <>
        {!embedded && <PageHeader title="취업 준비" icon={MenuBookOutlined} />}
        <EmptyState icon={MenuBookOutlined}
          title={offline ? '기기에 저장된 취업 준비 글이 없어요' : '로그인하고 글을 확인하세요'}
          description={offline ? '인터넷에 연결된 상태에서 취업 준비를 열면 글과 필기를 저장할 수 있어요.' : undefined}
          action={offline
            ? <Button onClick={() => window.location.reload()}>다시 연결</Button>
            : <Button variant="contained" onClick={openLogin}>로그인</Button>} />
      </>
    )
  }

  return <ResearchLibrary key={member.memberId} embedded={embedded} />
}

function ResearchLibrary({ embedded }) {
  const [dark, setDark] = useState(false)
  const [offlineBusy, setOfflineBusy] = useState(false)
  const themeLabel = dark ? '밝은 테마로 전환' : '어두운 테마로 전환'
  const access = useMemberData(researchAccess, null)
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
        <Stack component="nav" direction="row" spacing={.5} useFlexGap aria-label="취업 준비 메뉴" sx={{
          justifyContent: 'flex-end',
          alignItems: 'center',
          flexWrap: 'wrap',
          mb: 2,
          '& .MuiButton-root': { minWidth: 0, px: { xs: 1, sm: 1.5 }, py: 1 },
          '& a[aria-current="page"]': { bgcolor: 'action.selected' },
        }}>
          <Button component={NavLink} to={index} end>전체 글</Button>
          <Button component={NavLink} to={library + '/done'}>정리 완료</Button>
          <Button component={NavLink} to={library + '/drafts'}>정리 중</Button>
          <Button component={NavLink} to={library + '/unused'}>사용 안 함</Button>
          <Button component={NavLink} to={library + '/write'}>글쓰기</Button>
          <Tooltip title={themeLabel}>
            <IconButton aria-label={themeLabel} color="primary" onClick={() => setDark((value) => !value)}>
              {dark ? <LightModeOutlined /> : <DarkModeOutlined />}
            </IconButton>
          </Tooltip>
        </Stack>
      </div>
      {offlineAvailable() && <OfflineControls busy={offlineBusy} setBusy={setOfflineBusy} />}
      <div id="research-library" className="research-library" data-theme={dark ? 'dark' : 'light'}
        data-embedded={embedded || undefined} data-android-app={isAndroid() || undefined} inert={offlineBusy}>
        <Routes>
          <Route index element={<HomePage key="index" isIndex />} />
          <Route path="library/done" element={<HomePage key="done" />} />
          <Route path="library/drafts" element={<HomePage key="draft" status="draft" />} />
          <Route path="library/unused" element={<HomePage key="unused" status="unused" />} />
          <Route path="library/search" element={<SearchPage />} />
          <Route path="library/write" element={<EditRoute />} />
          <Route path="library/write/:slug" element={<EditRoute />} />
          <Route path=":slug" element={<PostRoute />} />
          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </div>
    </>
  )
}

function OfflineControls({ busy, setBusy }) {
  const [info, setInfo] = useState({ count: 0, pending: 0 })
  const [local, setLocal] = useState(localResearchActive)
  const [notice, setNotice] = useState(null)
  const [preparing, setPreparing] = useState(false)
  const { offline } = useAuth()

  useEffect(() => {
    let active = true
    const refresh = () => {
      setLocal(localResearchActive())
      readSnapshot().then((snapshot) => {
        if (active) setInfo(offlineInfo(snapshot))
      }).catch(() => {})
    }
    refresh()
    window.addEventListener(OFFLINE_CHANGED, refresh)
    return () => {
      active = false
      window.removeEventListener(OFFLINE_CHANGED, refresh)
    }
  }, [])

  useEffect(() => {
    if (!packagedAndroid || offline) return
    let active = true
    readSnapshot().then(async (snapshot) => {
      if (!active || snapshot || localResearchActive()) return
      setPreparing(true)
      try {
        await downloadResearch({ onlyIfMissing: true })
      } catch {
        // The download button remains available if the initial connection was interrupted.
      } finally {
        if (active) setPreparing(false)
      }
    }).catch(() => {})
    return () => { active = false }
  }, [offline])

  const run = async (action) => {
    setBusy(true)
    setNotice(null)
    try {
      if (action === 'sync') {
        const saves = []
        window.dispatchEvent(new CustomEvent('odyssey:flush-research', { detail: { waitUntil: (save) => saves.push(save) } }))
        if ((await Promise.all(saves)).includes(false)) throw new Error('저장하지 못한 필기가 있습니다. 필기를 다시 저장해 주세요.')
        const conflicts = await uploadResearch()
        if (conflicts.length) {
          setNotice({ severity: 'warning', text: `웹에서 변경된 글 또는 필기가 있어 기기에 보관했습니다. ${conflicts.join(', ')}` })
        } else {
          window.location.reload()
        }
      } else {
        const saved = await downloadResearch()
        setNotice({ severity: 'success', text: `글 ${saved.count}개와 필기를 기기에 저장했습니다.` })
        if (offline) window.location.reload()
      }
    } catch (error) {
      setNotice({ severity: 'warning', text: error instanceof TypeError || error.name === 'TimeoutError' ? '서버에 연결할 수 없습니다. 연결이 돌아오면 다시 시도해 주세요.' : error.message })
    } finally {
      setBusy(false)
    }
  }

  return (
    <Stack gap={1} sx={{ mb: 2 }}>
      <Stack direction="row" spacing={1} useFlexGap sx={{ alignItems: 'center', flexWrap: 'wrap' }}>
        <Button size="small" disabled={busy || preparing || info.pending > 0} onClick={() => run('download')}>
          {preparing ? '오프라인용 글·필기 저장 중…' : info.count > 0 ? '기기에 저장한 글 새로 받기' : '오프라인용 글·필기 저장'}
        </Button>
        {local && (
          <Button size="small" disabled={busy} onClick={() => info.pending ? run('sync') : window.location.reload()}>
            {info.pending ? '기기 변경사항 보내기' : '서버 다시 연결'}
          </Button>
        )}
      </Stack>
      {local && (
        <Alert severity="info">
          기기에 저장한 글을 보고 있습니다. 수정과 필기는 기기에 먼저 저장됩니다.
          {info.pending > 0 && ` 서버에 보낼 변경이 있는 글 ${info.pending}개.`}
        </Alert>
      )}
      {notice && <Alert severity={notice.severity}>{notice.text}</Alert>}
    </Stack>
  )
}
