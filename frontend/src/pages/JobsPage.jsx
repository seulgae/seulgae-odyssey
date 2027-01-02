import { useRef, useState } from 'react'
import WorkOutlineOutlined from '@mui/icons-material/WorkOutlineOutlined'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Chip from '@mui/material/Chip'
import Pagination from '@mui/material/Pagination'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import { createJob, deleteJob, fetchJobs, setJobStatus, updateJob } from '../api/odyssey.js'
import { useAuth } from '../auth/authContext.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import JobCard from '../features/job/JobCard.jsx'
import JobDetailsDialog from '../features/job/JobDetailsDialog.jsx'
import JobFormDialog from '../features/job/JobFormDialog.jsx'
import { postingKey } from '../features/job/jobPosting.js'
import { JOB_STATUS, JOB_STATUS_KEYS } from '../features/job/jobMeta.js'
import useMemberData from '../hooks/useMemberData.js'
import { connectionFailed, offlineAccount, packagedAndroid, readSavedJobs, writeSavedJobs } from '../offline/storage.js'

// 로그인 전(둘러보기)에는 서버에 요청하지 않고 빈 목록을 보여준다.
const EMPTY_LIST = []
const EMPTY_RESULT = { items: EMPTY_LIST }
const PAGE_SIZE = 12

async function loadJobList() {
  const member = packagedAndroid ? offlineAccount() : null
  try {
    const items = await fetchJobs(member ? { signal: AbortSignal.timeout(5000) } : undefined)
    if (member) await writeSavedJobs(member, items).catch(() => {})
    return { items }
  } catch (error) {
    if (!member || !connectionFailed(error)) throw error
    return loadSavedJobList()
  }
}

async function loadSavedJobList() {
  const member = offlineAccount()
  const saved = member ? await readSavedJobs(member.memberId) : null
  if (offlineAccount() !== member) throw new Error('로그인 계정이 바뀌었습니다.')
  return { items: saved?.items ?? EMPTY_LIST, cached: true, hasSavedData: Boolean(saved) }
}

/** 내 채용 지원 내역을 조회하고 추가, 수정, 삭제한다. */
export default function JobsPage() {
  const { requireLogin, openLogin, offline } = useAuth()
  const { data, error, loading, reload, isGuest } = useMemberData(offline ? loadSavedJobList : loadJobList, EMPTY_RESULT)
  const [filter, setFilter] = useState('ALL')
  const [search, setSearch] = useState('')
  const [requestedPage, setRequestedPage] = useState(1)
  const [editing, setEditing] = useState(null)
  const [selectedId, setSelectedId] = useState(null)
  const [statusBusy, setStatusBusy] = useState(false)
  const [statusError, setStatusError] = useState(null)
  const listRef = useRef(null)

  const applications = isGuest ? EMPTY_LIST : data?.items ?? EMPTY_LIST
  const readOnly = Boolean(data?.cached || offline)
  const query = search.trim().toLowerCase()
  const jobs = applications.filter((job) =>
    (filter === 'ALL' || job.status === filter) &&
    [job.companyName, job.positionTitle].some((value) => value?.toLowerCase().includes(query)))
  const selectedJob = applications.find((job) => job.id === selectedId)
  const findDuplicate = (url) => {
    const key = postingKey(url)
    return key && applications.find((job) => job.id !== editing?.id && postingKey(job.postingUrl) === key)
  }
  const pageCount = Math.ceil(jobs.length / PAGE_SIZE)
  const page = Math.min(requestedPage, Math.max(1, pageCount))
  const visibleJobs = jobs.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE)
  const countOf = (status) => applications.filter((job) => job.status === status).length
  const selectFilter = (status) => {
    setFilter(status)
    setRequestedPage(1)
  }

  const changeStatus = async (job, status) => {
    setStatusBusy(true)
    setStatusError(null)
    try {
      await setJobStatus(job.id, status)
      reload()
    } catch (e) {
      setStatusError(e.message)
    } finally {
      setStatusBusy(false)
    }
  }

  const save = async (form) => {
    if (editing.id) {
      await updateJob(editing.id, form)
    } else {
      const created = await createJob(form)
      setSearch('')
      selectFilter('ALL')
      setSelectedId(created.id)
    }
    setEditing(null)
    reload()
  }

  const remove = async () => {
    await deleteJob(editing.id)
    setEditing(null)
    setSelectedId(null)
    reload()
  }

  return (
    <>
      <PageHeader
        title="회사 지원 현황"
        icon={WorkOutlineOutlined}
        addLabel="지원 내역 추가"
        onAdd={readOnly ? undefined : () => requireLogin() && setEditing({})}
      />
      {readOnly && <Alert severity="info" sx={{ mb: 2 }}
        action={<Button size="small" onClick={() => window.location.reload()}>다시 연결</Button>}>
        {data?.hasSavedData
          ? '기기에 저장된 지원 현황입니다. 추가와 수정은 다시 연결한 뒤 할 수 있어요.'
          : '기기에 저장된 지원 현황이 없습니다. 온라인에서 채용현황을 열면 기기에 저장돼요.'}
      </Alert>}

      {!isGuest && (
        <TextField
          label="회사·포지션 검색"
          size="small"
          value={search}
          onChange={(event) => {
            setSearch(event.target.value)
            setRequestedPage(1)
          }}
          sx={{ mb: 2, width: { xs: '100%', sm: 320 } }}
        />
      )}

      {/* 단계 필터: 모바일에서는 옆으로 넘겨서 선택 */}
      <Stack
        direction="row"
        spacing={1}
        sx={{ mb: 2, overflowX: 'auto', pb: 0.5, mx: { xs: -2, sm: 0 }, px: { xs: 2, sm: 0 }, scrollbarWidth: 'none' }}
      >
        <Chip
          label={`전체 ${data ? applications.length : ''}`}
          color={filter === 'ALL' ? 'primary' : 'default'}
          variant={filter === 'ALL' ? 'filled' : 'outlined'}
          onClick={() => selectFilter('ALL')}
        />
        {JOB_STATUS_KEYS.map((key) => (
          <Chip
            key={key}
            label={`${JOB_STATUS[key].label} ${data ? countOf(key) : ''}`}
            color={filter === key ? 'primary' : 'default'}
            variant={filter === key ? 'filled' : 'outlined'}
            onClick={() => selectFilter(key)}
          />
        ))}
      </Stack>

      <LoadState loading={loading} error={error} data={data} onRetry={reload} />
      {statusError && !isGuest && <Alert severity="error" sx={{ mb: 2 }}>{statusError}</Alert>}

      {data &&
        (jobs.length === 0 ? (
          <Card>
            <EmptyState
              icon={WorkOutlineOutlined}
              title={isGuest && !readOnly ? '로그인하면 지원 현황을 기록할 수 있어요' : query ? '검색 결과가 없어요' : filter === 'ALL' ? '기록한 지원 내역이 없어요' : '이 단계의 지원 내역이 없어요'}
              action={isGuest && !readOnly ? <Button variant="contained" onClick={openLogin}>로그인하고 시작하기</Button> : null}
            />
          </Card>
        ) : (
          <Card ref={listRef} component="section" aria-label="회사 지원 목록">
            <Box sx={{ display: { xs: 'none', md: 'grid' }, gridTemplateColumns: 'minmax(0, 1fr) 9rem 8rem 8rem', gap: 2, px: 2, py: 1, bgcolor: 'action.hover', typography: 'caption', color: 'text.secondary' }}>
              <span>회사 · 포지션</span>
              <span>진행 단계</span>
              <span>지원일 / 마감</span>
              <span>이력서 열람</span>
            </Box>
            {visibleJobs.map((job) => (
              <JobCard key={job.id} job={job} onOpen={() => setSelectedId(job.id)} onStatusChange={changeStatus} statusBusy={statusBusy || readOnly} />
            ))}
          </Card>
        ))}

      {pageCount > 1 && (
        <Pagination
          count={pageCount}
          page={page}
          onChange={(_, nextPage) => {
            setRequestedPage(nextPage)
            listRef.current?.scrollIntoView({ block: 'start' })
          }}
          aria-label="지원 현황 페이지"
          getItemAriaLabel={(type, number) => {
            if (type === 'previous') return '이전 페이지'
            if (type === 'next') return '다음 페이지'
            return number == null ? undefined : `${number}페이지`
          }}
          color="primary"
          sx={{ mt: 2, '& .MuiPagination-ul': { justifyContent: 'center' } }}
        />
      )}

      {selectedJob && !editing && !isGuest && (
        <JobDetailsDialog job={selectedJob} onClose={() => setSelectedId(null)}
          onEdit={readOnly ? undefined : () => setEditing(selectedJob)} />
      )}
      {editing && !isGuest && (
        <JobFormDialog
          job={editing.id ? editing : null}
          onClose={() => setEditing(null)}
          onSave={save}
          onDelete={remove}
          findDuplicate={findDuplicate}
          onOpenDuplicate={(id) => {
            setEditing(null)
            setSelectedId(id)
          }}
        />
      )}
    </>
  )
}
