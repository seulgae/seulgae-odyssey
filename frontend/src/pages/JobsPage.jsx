import { useRef, useState } from 'react'
import AutoAwesomeRounded from '@mui/icons-material/AutoAwesomeRounded'
import WorkOutlineOutlined from '@mui/icons-material/WorkOutlineOutlined'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Chip from '@mui/material/Chip'
import Pagination from '@mui/material/Pagination'
import Stack from '@mui/material/Stack'
import { createJob, deleteJob, fetchJobs, setJobStatus, updateJob, updateJobPostings } from '../api/odyssey.js'
import { useAuth } from '../auth/authContext.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import JobBulkAiDialog from '../features/job/JobBulkAiDialog.jsx'
import JobCard from '../features/job/JobCard.jsx'
import JobFormDialog from '../features/job/JobFormDialog.jsx'
import { JOB_STATUS, JOB_STATUS_KEYS } from '../features/job/jobMeta.js'
import useMemberData from '../hooks/useMemberData.js'

// 로그인 전(둘러보기)에는 서버에 요청하지 않고 빈 목록을 보여준다.
const EMPTY_LIST = []
const PAGE_SIZE = 8

/** 내 채용 지원 내역을 조회하고 추가, 수정, 삭제한다. */
export default function JobsPage() {
  const { requireLogin, openLogin } = useAuth()
  const { data, error, loading, reload, isGuest } = useMemberData(fetchJobs, EMPTY_LIST)
  const [filter, setFilter] = useState('ALL')
  const [requestedPage, setRequestedPage] = useState(1)
  const [editing, setEditing] = useState(null)
  const [statusBusy, setStatusBusy] = useState(false)
  const [statusError, setStatusError] = useState(null)
  const [updatedCount, setUpdatedCount] = useState(0)
  const listRef = useRef(null)

  const applications = isGuest ? EMPTY_LIST : data ?? EMPTY_LIST
  const jobs = filter === 'ALL' ? applications : applications.filter((job) => job.status === filter)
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
    if (editing.id) await updateJob(editing.id, form)
    else await createJob(form)
    setEditing(null)
    reload()
  }

  const remove = async () => {
    await deleteJob(editing.id)
    setEditing(null)
    reload()
  }

  const savePostings = async (updates) => {
    await updateJobPostings(updates)
    setEditing(null)
    setUpdatedCount(updates.length)
    reload()
  }

  return (
    <>
      <PageHeader
        title="회사 지원 현황"
        icon={WorkOutlineOutlined}
        addLabel="지원 내역 추가"
        onAdd={() => requireLogin() && setEditing({})}
        extraAction={
          <Button
            variant="outlined"
            startIcon={<AutoAwesomeRounded />}
            onClick={() => requireLogin() && setEditing({ openAi: true })}
            sx={{ minHeight: 44 }}
          >
            AI 답변
          </Button>
        }
      />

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
      {updatedCount > 0 && !isGuest && (
        <Alert severity="success" sx={{ mb: 2 }} onClose={() => setUpdatedCount(0)}>
          공고 {updatedCount}건을 수정했어요.
        </Alert>
      )}

      {data &&
        (jobs.length === 0 ? (
          <Card>
            <EmptyState
              icon={WorkOutlineOutlined}
              title={isGuest ? '로그인하면 지원 현황을 기록할 수 있어요' : filter === 'ALL' ? '기록한 지원 내역이 없어요' : '이 단계의 지원 내역이 없어요'}
              description={!isGuest && filter === 'ALL' ? '관심 있는 회사부터 추가해 보세요.' : undefined}
              action={isGuest ? <Button variant="contained" onClick={openLogin}>로그인하고 시작하기</Button> : null}
            />
          </Card>
        ) : (
          <Box
            ref={listRef}
            sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', md: 'repeat(2, 1fr)' },
              gap: { xs: 1.5, md: 2 },
            }}
          >
            {visibleJobs.map((job) => (
              <JobCard key={job.id} job={job} onEdit={setEditing} onStatusChange={changeStatus} statusBusy={statusBusy} />
            ))}
          </Box>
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

      {editing?.bulkAi && !isGuest && (
        <JobBulkAiDialog jobs={applications} onClose={() => setEditing(null)} onSave={savePostings} />
      )}
      {editing && !editing.bulkAi && !isGuest && (
        <JobFormDialog
          job={editing.id ? editing : null}
          openAi={editing.openAi}
          onClose={() => setEditing(null)}
          onSave={save}
          onDelete={remove}
          onBulkAi={applications.length > 0 ? () => setEditing({ bulkAi: true }) : undefined}
        />
      )}
    </>
  )
}
