import { useState } from 'react'
import MenuBookOutlined from '@mui/icons-material/MenuBookOutlined'
import Box from '@mui/material/Box'
import Card from '@mui/material/Card'
import Pagination from '@mui/material/Pagination'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { createStudy, deleteStudy, fetchStudies, setStudyProgress, updateStudy } from '../api/odyssey.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import StudyCard from '../features/study/StudyCard.jsx'
import StudyFormDialog from '../features/study/StudyFormDialog.jsx'
import Button from '@mui/material/Button'
import { useAuth } from '../auth/authContext.js'
import useMemberData from '../hooks/useMemberData.js'

// 로그인 전(둘러보기)에는 서버에 요청하지 않고 빈 목록을 보여준다.
const EMPTY_LIST = []
const PAGE_SIZE = 10

/**
 * 학습 진도를 등록·구독 순으로 표시하고, 페이지당 10건을 보여준다.
 * @author seulgae
 * @version 1.0, 학습 상태 요약과 진행률 카드 배치 개선
 * @see StudyCard
 */
export default function StudiesPage() {
  const { requireLogin, openLogin } = useAuth()
  const { data, error, loading, reload, isGuest } = useMemberData(fetchStudies, EMPTY_LIST)
  const [editing, setEditing] = useState(null)
  const [page, setPage] = useState(1)
  const pageCount = Math.ceil((data?.length ?? 0) / PAGE_SIZE)
  const currentPage = Math.min(page, Math.max(1, pageCount))
  const offset = (currentPage - 1) * PAGE_SIZE
  const visibleStudies = data?.slice(offset, offset + PAGE_SIZE) ?? EMPTY_LIST
  const progressCounts = [
    { label: '전체', value: data?.length },
    { label: '진행 중', value: data?.filter(({ status }) => status === 'IN_PROGRESS').length },
    { label: '완료', value: data?.filter(({ status }) => status === 'COMPLETED').length },
  ]

  /**
   * 학습의 완료 분량을 변경한다.
   * @param {object} study 대상 학습 항목
   * @param {number} delta 분량 변경 값
   */
  const step = async (study, delta) => {
    await setStudyProgress(study.id, study.currentAmount + delta)
    reload()
  }

  /**
   * 학습을 등록하거나 수정하고 목록을 갱신한다.
   * @param {object} form 학습 양식
   */
  const save = async (form) => {
    if (editing.id) await updateStudy(editing.id, form)
    else await createStudy(form)
    setEditing(null)
    reload()
  }

  /** 편집 중인 항목을 삭제하고 표시 중인 페이지를 갱신한다. */
  const remove = async () => {
    await deleteStudy(editing.id)
    setPage(Math.min(currentPage, Math.max(1, Math.ceil((data.length - 1) / PAGE_SIZE))))
    setEditing(null)
    reload()
  }

  return (
    <>
      <PageHeader
        title="학습 진도"
        icon={MenuBookOutlined}
        description="읽는 책과 듣는 강의의 진행률을 확인해요."
        addLabel="학습 추가"
        onAdd={() => requireLogin() && setEditing({})}
      />

      <LoadState loading={loading} error={error} data={data} onRetry={reload} />

      {data &&
        (data.length === 0 ? (
          <Card>
            <EmptyState
              icon={MenuBookOutlined}
              title={isGuest ? '로그인하면 학습 진도를 기록할 수 있어요' : '기록한 학습이 없어요'}
              description={isGuest ? undefined : '읽는 책이나 듣는 강의를 추가해 보세요.'}
              action={isGuest ? <Button variant="contained" onClick={openLogin}>로그인하고 시작하기</Button> : null}
            />
          </Card>
        ) : (
          <>
            <Card component="dl" aria-label="학습 상태 요약" sx={{
              display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', m: 0, mb: 2,
              p: 0.5,
            }}>
              {progressCounts.map(({ label, value }) => (
                <Box key={label} sx={{
                  display: 'flex', alignItems: 'center', justifyContent: 'center', flexWrap: 'wrap',
                  gap: 0.75, p: 1, '&:not(:last-child)': { borderRight: 1, borderColor: 'divider' },
                }}>
                  <Typography component="dt" variant="body2" color="text.secondary">{label}</Typography>
                  <Typography component="dd" sx={{ m: 0, fontWeight: 800, fontVariantNumeric: 'tabular-nums' }}>{value}</Typography>
                </Box>
              ))}
            </Card>
            <Box sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, 1fr)', lg: 'repeat(3, 1fr)' },
              gap: { xs: 1.5, md: 2.5 },
            }}>
              {visibleStudies.map((study) => (
                <StudyCard key={study.id} study={study} onStep={step} onEdit={setEditing} />
              ))}
            </Box>
            {pageCount > 1 && (
              <Stack sx={{ alignItems: 'center', mt: 3 }}>
                <Pagination count={pageCount} page={currentPage} onChange={(_, next) => setPage(next)}
                  aria-label="학습 진도 페이지" color="primary" shape="rounded" siblingCount={0} />
              </Stack>
            )}
          </>
        ))}

      {editing && (
        <StudyFormDialog
          study={editing.id ? editing : null}
          onClose={() => setEditing(null)}
          onSave={save}
          onDelete={remove}
        />
      )}
    </>
  )
}
