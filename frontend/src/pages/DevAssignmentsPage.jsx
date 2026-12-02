import { useState } from 'react'
import CodeRounded from '@mui/icons-material/CodeRounded'
import BugReportOutlined from '@mui/icons-material/BugReportOutlined'
import DeleteSweepOutlined from '@mui/icons-material/DeleteSweepOutlined'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Checkbox from '@mui/material/Checkbox'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { Link, useNavigate } from 'react-router-dom'
import { deleteSelectedTodos, fetchTodos } from '../api/odyssey.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import { useAuth } from '../auth/authContext.js'
import IncidentCreateDialog from '../features/incident/IncidentCreateDialog.jsx'
import DevAssignmentDialog from '../features/todo/DevAssignmentDialog.jsx'
import useMemberData from '../hooks/useMemberData.js'
import { tokens } from '../app/theme.js'

const EMPTY_TODOS = []

/**
 * 개발 과제 목록. 위쪽 "개발 과제 추가" 로 AI 가 만든 과제 JSON 을 붙여넣어 등록한다.
 * "선택 삭제" 로 여러 과제를 골라 한 번에 지운다. (일정 플래너와 같은 방식)
 * "장애 과제 만들기" 로 실습 저장소에 장애를 심은 SM 유지보수 과제를 받는다.
 * @author seulgae
 * @version 1.3, 장애 과제 만들기
 * @see "DevAssignmentDialog"
 */
export default function DevAssignmentsPage() {
  const { data, error, loading, reload, isGuest } = useMemberData(fetchTodos, EMPTY_TODOS)
  const items = (data ?? EMPTY_TODOS).filter((todo) => todo.developmentAssignment)
  const { requireLogin } = useAuth()
  const navigate = useNavigate()
  const [adding, setAdding] = useState(false)
  const [incidentOpen, setIncidentOpen] = useState(false)
  const [selection, setSelection] = useState(null) // null: 선택 모드 아님, Set: 고른 과제 ID
  const [deleting, setDeleting] = useState(false)
  const [deleteError, setDeleteError] = useState(null)

  const selectedIds = selection ? items.filter(({ id }) => selection.has(id)).map(({ id }) => id) : []
  const allSelected = items.length > 0 && items.every(({ id }) => selection?.has(id))

  /**
   * 한 과제를 삭제 대상에 넣거나 뺀다.
   * @param {number} id 과제 ID
   */
  const toggle = (id) => {
    const next = new Set(selection)
    if (next.has(id)) next.delete(id)
    else next.add(id)
    setSelection(next)
  }

  /** 모두 선택하거나 모두 해제한다. */
  const toggleAll = () => setSelection(allSelected ? new Set() : new Set(items.map(({ id }) => id)))

  /** 확인 후 고른 과제를 지운다. */
  const removeSelected = async () => {
    if (!window.confirm(`선택한 개발 과제 ${selectedIds.length}개를 삭제할까요? 되돌릴 수 없습니다.`)) return
    setDeleting(true)
    setDeleteError(null)
    try {
      await deleteSelectedTodos(selectedIds)
      setSelection(null)
      reload()
    } catch (problem) {
      setDeleteError(problem.message)
    } finally {
      setDeleting(false)
    }
  }

  return (
    <>
      <PageHeader icon={CodeRounded} title="개발 과제" addLabel="개발 과제 추가"
        onAdd={() => requireLogin() && setAdding(true)}
        extraAction={!isGuest && !selection && (
          <Stack direction="row" useFlexGap sx={{ gap: 1, flexWrap: 'wrap' }}>
            <Button variant="outlined" color="error" startIcon={<BugReportOutlined />}
              onClick={() => requireLogin() && setIncidentOpen(true)}>
              장애 과제 만들기
            </Button>
            <Button variant="outlined" startIcon={<DeleteSweepOutlined />} disabled={items.length === 0 || loading}
              onClick={() => {
                setDeleteError(null)
                setSelection(new Set())
              }}>
              선택 삭제
            </Button>
          </Stack>
        )} />
      {incidentOpen && <IncidentCreateDialog onClose={() => setIncidentOpen(false)} onCreated={(incident) => {
        setIncidentOpen(false)
        navigate(`/dev-assignments/${incident.todoId}`)
      }} />}
      {adding && <DevAssignmentDialog onClose={() => setAdding(false)} onDone={() => {
        setAdding(false)
        reload()
      }} />}

      {selection && (
        <Stack direction="row" useFlexGap sx={{
          justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 0.75,
          bgcolor: tokens.dangerSoft, border: `1px solid ${tokens.dangerLine}`, borderRadius: 1, p: 1, mb: 1.5,
        }}>
          <Typography variant="body2" color="error.dark" sx={{ fontWeight: 700, px: 0.5 }} role="status">
            {selectedIds.length}개 선택됨
          </Typography>
          <Stack direction="row" useFlexGap sx={{ flexWrap: 'wrap', gap: 0.5 }}>
            <Button disabled={items.length === 0 || deleting} onClick={toggleAll}>
              {allSelected ? '전체 선택 해제' : '전체 선택'}
            </Button>
            <Button disabled={deleting} onClick={() => {
              setSelection(null)
              setDeleteError(null)
            }}>취소</Button>
            <Button color="error" variant="contained" disabled={!selectedIds.length || deleting} onClick={removeSelected}>
              삭제
            </Button>
          </Stack>
        </Stack>
      )}
      {deleteError && <Alert severity="error" sx={{ mb: 1.5 }}>{deleteError}</Alert>}

      <LoadState data={data} error={error} loading={loading} onRetry={reload} />
      {data && items.length === 0 && (
        <Card>
          <EmptyState icon={CodeRounded} title={isGuest ? '로그인하면 개발 과제를 볼 수 있어요' : '등록한 개발 과제가 없어요'}
            action={isGuest ? null : <Button variant="contained" onClick={() => setAdding(true)}>개발 과제 추가</Button>} />
        </Card>
      )}
      <Stack spacing={1.25}>
        {items.map((todo) => {
          const selected = Boolean(selection?.has(todo.id))
          return (
            <Card key={todo.id} sx={{ p: 2, display: 'flex', alignItems: 'center', gap: 1,
              ...(selected && { bgcolor: tokens.dangerSoft }) }}>
              {selection && (
                <Checkbox checked={selected} disabled={deleting} onChange={() => toggle(todo.id)}
                  slotProps={{ input: { 'aria-label': `${todo.title} 삭제 대상 선택` } }} />
              )}
              <Box sx={{ minWidth: 0, flex: 1 }}>
                {selection ? (
                  <Typography onClick={() => !deleting && toggle(todo.id)}
                    sx={{ px: 1, py: 0.75, fontWeight: 600, color: 'primary.main', cursor: 'pointer', overflowWrap: 'anywhere' }}>
                    {todo.title}
                  </Typography>
                ) : (
                  <Button component={Link} to={`/dev-assignments/${todo.id}`} sx={{ textAlign: 'left', minWidth: 0, overflowWrap: 'anywhere' }}>
                    {todo.title}
                  </Button>
                )}
                <Typography variant="body2" color="text.secondary" sx={{ px: 1 }}>
                  {[todo.startDate !== todo.dueDate && todo.startDate, todo.dueDate].filter(Boolean).join(' ~ ')}
                  {todo.completed ? ' · 완료' : ''}
                </Typography>
              </Box>
            </Card>
          )
        })}
      </Stack>
    </>
  )
}
