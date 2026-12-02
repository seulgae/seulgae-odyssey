import { useState } from 'react'
import DeleteSweepOutlined from '@mui/icons-material/DeleteSweepOutlined'
import MenuBookOutlined from '@mui/icons-material/MenuBookOutlined'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Card from '@mui/material/Card'
import Pagination from '@mui/material/Pagination'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { createStudy, deleteSelectedStudies, deleteStudy, fetchStudies, setStudyProgress, updateStudy } from '../api/odyssey.js'
import { tokens } from '../app/theme.js'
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
const PAGE_SIZE = 9

/**
 * 학습 진도를 등록·구독 순으로 표시하고, 페이지당 9건을 보여준다.
 * "선택 삭제" 로 여러 항목을 한 번에 지운다. 문제집 항목은 구독 취소되어 그 문제집의 답안·채점·메모·오답 노트도 함께 지워진다.
 * @author seulgae
 * @version 1.1, 선택 삭제·전체 선택 (문제집은 구독 취소)
 * @see StudyCard
 */
export default function StudiesPage() {
  const { requireLogin, openLogin } = useAuth()
  const { data, error, loading, reload, isGuest } = useMemberData(fetchStudies, EMPTY_LIST)
  const [editing, setEditing] = useState(null)
  const [page, setPage] = useState(1)
  const [selection, setSelection] = useState(null) // null: 선택 모드 아님, Set: 고른 학습 ID
  const [deleting, setDeleting] = useState(false)
  const [deleteError, setDeleteError] = useState(null)
  const pageCount = Math.ceil((data?.length ?? 0) / PAGE_SIZE)
  const currentPage = Math.min(page, Math.max(1, pageCount))
  const offset = (currentPage - 1) * PAGE_SIZE
  const visibleStudies = data?.slice(offset, offset + PAGE_SIZE) ?? EMPTY_LIST
  const progressCounts = [
    { label: '전체', value: data?.length },
    { label: '진행 중', value: data?.filter(({ status }) => status === 'IN_PROGRESS').length },
    { label: '완료', value: data?.filter(({ status }) => status === 'COMPLETED').length },
  ]

  const all = data ?? EMPTY_LIST
  const selectedStudies = selection ? all.filter(({ id }) => selection.has(id)) : []
  const allSelected = all.length > 0 && all.every(({ id }) => selection?.has(id))

  /**
   * 한 학습을 삭제 대상에 넣거나 뺀다.
   * @param {number} id 학습 ID
   */
  const toggle = (id) => {
    const next = new Set(selection)
    if (next.has(id)) next.delete(id)
    else next.add(id)
    setSelection(next)
  }

  /** 확인 후 고른 학습을 지운다. 문제집 항목은 구독 취소된다. */
  const removeSelected = async () => {
    const books = selectedStudies.filter(({ bookId }) => bookId != null).length
    const message = `선택한 학습 ${selectedStudies.length}개를 삭제할까요?`
      + (books > 0 ? `\n문제집 ${books}개는 구독 취소되어 답안·채점 결과·메모·오답 노트가 모두 삭제됩니다.` : '')
      + '\n되돌릴 수 없습니다.'
    if (!window.confirm(message)) return
    setDeleting(true)
    setDeleteError(null)
    try {
      await deleteSelectedStudies(selectedStudies.map(({ id }) => id))
      setSelection(null)
      setPage(1)
      reload()
    } catch (problem) {
      setDeleteError(problem.message)
    } finally {
      setDeleting(false)
    }
  }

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
        extraAction={!isGuest && !selection && (
          <Button variant="outlined" startIcon={<DeleteSweepOutlined />} disabled={all.length === 0 || loading}
            onClick={() => {
              setDeleteError(null)
              setSelection(new Set())
            }}>
            선택 삭제
          </Button>
        )}
      />

      {selection && (
        <Stack direction="row" useFlexGap sx={{
          justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 0.75,
          bgcolor: tokens.dangerSoft, border: `1px solid ${tokens.dangerLine}`, borderRadius: 1, p: 1, mb: 1.5,
        }}>
          <Typography variant="body2" color="error.dark" sx={{ fontWeight: 700, px: 0.5 }} role="status">
            {selectedStudies.length}개 선택됨
            {selectedStudies.some(({ bookId }) => bookId != null) && ' · 문제집은 구독 취소'}
          </Typography>
          <Stack direction="row" useFlexGap sx={{ flexWrap: 'wrap', gap: 0.5 }}>
            <Button disabled={all.length === 0 || deleting}
              onClick={() => setSelection(allSelected ? new Set() : new Set(all.map(({ id }) => id)))}>
              {allSelected ? '전체 선택 해제' : `전체 선택 (${all.length})`}
            </Button>
            <Button disabled={deleting} onClick={() => {
              setSelection(null)
              setDeleteError(null)
            }}>취소</Button>
            <Button color="error" variant="contained" disabled={!selectedStudies.length || deleting} onClick={removeSelected}>
              삭제
            </Button>
          </Stack>
        </Stack>
      )}
      {deleteError && <Alert severity="error" sx={{ mb: 1.5 }}>{deleteError}</Alert>}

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
                <StudyCard key={study.id} study={study} onStep={step} onEdit={setEditing}
                  selecting={Boolean(selection)} selected={Boolean(selection?.has(study.id))} onToggle={toggle} />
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
