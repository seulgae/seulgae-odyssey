import { useState } from 'react'
import AutoAwesomeRounded from '@mui/icons-material/AutoAwesomeRounded'
import DeleteSweepOutlined from '@mui/icons-material/DeleteSweepOutlined'
import TaskAltOutlined from '@mui/icons-material/TaskAltOutlined'
import TodayOutlined from '@mui/icons-material/TodayOutlined'
import ChevronLeftRounded from '@mui/icons-material/ChevronLeftRounded'
import ChevronRightRounded from '@mui/icons-material/ChevronRightRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import IconButton from '@mui/material/IconButton'
import Stack from '@mui/material/Stack'
import Tab from '@mui/material/Tab'
import Tabs from '@mui/material/Tabs'
import ToggleButton from '@mui/material/ToggleButton'
import ToggleButtonGroup from '@mui/material/ToggleButtonGroup'
import Typography from '@mui/material/Typography'
import { Link, Navigate, useNavigate, useSearchParams } from 'react-router-dom'
import { createTodo, deleteSelectedTodos, deleteTodo, fetchTodos, setTodoCompleted, updateTodo } from '../api/odyssey.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import TodoDetailDialog from '../features/todo/TodoDetailDialog.jsx'
import DevAssignmentDialog from '../features/todo/DevAssignmentDialog.jsx'
import FoodRewardCard from '../features/todo/FoodRewardCard.jsx'
import TodoFeedbackDialog from '../features/todo/TodoFeedbackDialog.jsx'
import TodoFormDialog from '../features/todo/TodoFormDialog.jsx'
import TodoItem from '../features/todo/TodoItem.jsx'
import { useAuth } from '../auth/authContext.js'
import useMemberData from '../hooks/useMemberData.js'
import { formatDate, localDateOf, todayString } from '../utils/date.js'

const FILTERS = {
  open: { label: '진행 중', match: (todo) => !todo.completed && !todo.held },
  held: { label: '보류', match: (todo) => !todo.completed && todo.held },
  // 완료 처리한 날(완료 시각)이 오늘인 할 일. 마감일과는 상관없다
  doneToday: { label: '오늘 완료', match: (todo) => todo.completed && localDateOf(todo.completedAt) === todayString() },
  done: { label: '완료', match: (todo) => todo.completed },
  all: { label: '전체', match: () => true },
}

// 로그인 전(둘러보기)에는 서버에 요청하지 않고 빈 목록을 보여준다.
const EMPTY_LIST = []

/**
 * 기준일이 속한 주 또는 달의 마감일 범위를 계산한다.
 * @param {string} anchor 기준일 (YYYY-MM-DD)
 * @param {'week' | 'month'} view 기간 단위
 * @param {number} [offset=0] 이동할 기간 수
 * @returns {{start: string, end: string}} 양 끝을 포함하는 기간
 */
function getPeriod(anchor, view, offset = 0) {
  const start = new Date(`${anchor}T00:00:00Z`)
  const end = new Date(start)
  if (view === 'week') {
    start.setUTCDate(start.getUTCDate() - (start.getUTCDay() + 6) % 7 + offset * 7)
    end.setTime(start.getTime())
    end.setUTCDate(end.getUTCDate() + 6)
  } else {
    start.setUTCMonth(start.getUTCMonth() + offset, 1)
    end.setTime(start.getTime())
    end.setUTCMonth(end.getUTCMonth() + 1, 0)
  }
  return { start: start.toISOString().slice(0, 10), end: end.toISOString().slice(0, 10) }
}

/**
 * 할 일 목록과 상태 필터를 보여주고 상세 조회, 등록, 수정을 연결한다.
 * @author seulgae
 * @version 1.4, 보류 탭·AI 피드백
 * @see TodoDetailDialog
 */
export default function TodosPage({ upcomingOnly = false }) {
  const { requireLogin, openLogin } = useAuth()
  const navigate = useNavigate()
  const { data, error, loading, reload, isGuest } = useMemberData(fetchTodos, EMPTY_LIST)
  const [searchParams, setSearchParams] = useSearchParams()
  const [filter, setFilter] = useState('open')
  const [view, setView] = useState('all')
  const [anchor, setAnchor] = useState(todayString)
  const [selection, setSelection] = useState(null)
  const [editing, setEditing] = useState(null) // null: 닫힘, {}: 새로 추가, todo: 수정
  const [deleting, setDeleting] = useState(false)
  const [deleteError, setDeleteError] = useState(null)
  const [developmentOpen, setDevelopmentOpen] = useState(false)
  const [feedbackOpen, setFeedbackOpen] = useState(false)

  const period = view === 'all' ? null : getPeriod(anchor, view)
  const today = todayString()
  const regularTodos = (data ?? []).filter(({ developmentAssignment }) => !developmentAssignment)
  // 오늘 To-do List: 오늘 마감인 할 일 + 마감이 지났는데 아직 끝내지 못한 할 일
  const periodTodos = upcomingOnly
    ? regularTodos.filter(({ dueDate, completed }) => dueDate && (dueDate === today || (dueDate < today && !completed)))
    : period
      ? regularTodos.filter(({ dueDate }) => dueDate && dueDate >= period.start && dueDate <= period.end)
      : regularTodos
  const todos = periodTodos.filter(FILTERS[filter].match)
  const selectedIds = selection ? regularTodos.filter(({ id }) => selection.has(id)).map(({ id }) => id) : []
  const allVisibleSelected = todos.length > 0 && todos.every(({ id }) => selection?.has(id))
  const detailId = searchParams.get('todo')
  const detail = data?.find(({ id }) => String(id) === detailId)
  const counts = Object.fromEntries(
    Object.entries(FILTERS).map(([key, f]) => [key, periodTodos.filter(f.match).length]),
  )

  /**
   * 표시 기간을 바꾸고 기존 삭제 선택을 해제한다.
   * @param {string} date 새 기준일
   */
  const showPeriod = (date) => {
    setAnchor(date)
    setSelection(null)
    setDeleteError(null)
  }

  /**
   * URL에 상세 항목을 기록하거나 상세 표시를 해제한다.
   * @param {?number} id 상세를 열 할 일 ID. 닫을 때는 null.
   */
  const setDetailId = (id) => {
    if (id === null && detailId === null) return
    setSearchParams((current) => {
      const next = new URLSearchParams(current)
      if (id === null) next.delete('todo')
      else next.set('todo', String(id))
      return next
    }, { replace: true })
  }

  /** 체크박스에서 바꾼 완료 상태를 저장하고 목록을 갱신한다. */
  const toggle = async (todo, completed) => {
    await setTodoCompleted(todo.id, completed)
    reload()
  }

  /** 등록 또는 수정을 저장한 뒤 팝업을 닫고 목록을 갱신한다. */
  const save = async (form) => {
    if (editing.id) await updateTodo(editing.id, form)
    else await createTodo(form)
    setEditing(null)
    setDetailId(null)
    reload()
  }

  /**
   * 삭제를 확인한 뒤 목록을 갱신한다.
   * @param {object} [todo] 상세에서 선택한 할 일. 생략하면 목록에서 선택한 항목을 삭제한다.
   */
  const remove = async (todo) => {
    const message = todo
      ? `'${todo.title}' 할 일을 삭제할까요? 되돌릴 수 없습니다.`
      : `선택한 할 일 ${selectedIds.length}개를 삭제할까요? 되돌릴 수 없습니다.`
    if (!window.confirm(message)) return

    setDeleting(true)
    setDeleteError(null)
    try {
      if (todo) await deleteTodo(todo.id)
      else {
        await deleteSelectedTodos(selectedIds)
        setSelection(null)
      }
      setDetailId(null)
      reload()
    } catch (error) {
      setDeleteError(error.message)
    } finally {
      setDeleting(false)
    }
  }

  /**
   * 목록의 한 항목을 삭제 대상에 추가하거나 제외한다.
   * @param {number} id 할 일 ID
   */
  const toggleSelection = (id) => {
    const next = new Set(selection)
    if (next.has(id)) next.delete(id)
    else next.add(id)
    setSelection(next)
  }

  /** 현재 탭에 보이는 할 일을 모두 선택하거나 모두 해제한다. */
  const toggleVisibleSelection = () => {
    const next = new Set(selection)
    for (const { id } of todos) {
      if (allVisibleSelected) next.delete(id)
      else next.add(id)
    }
    setSelection(next)
  }

  /**
   * 할 일 상세 화면을 연다.
   * @param {number} id 할 일 ID
   */
  const openDetail = (id) => {
    setDeleteError(null)
    setDetailId(id)
  }

  if (detail?.developmentAssignment) return <Navigate to={`/dev-assignments/${detail.id}`} replace />

  return (
    <>
      <PageHeader
        title={upcomingOnly ? '오늘 To-do List' : '일정 플래너'}
        icon={upcomingOnly ? TodayOutlined : TaskAltOutlined}
        description={upcomingOnly ? '오늘 마감인 할 일과 아직 못 끝낸 지난 할 일을 보여줘요.' : '마감일이 가까운 순서로 정리했어요.'}
        addLabel="할 일 추가"
        onAdd={() => requireLogin() && setEditing({})}
        extraAction={
          <>
            <Button variant="outlined" startIcon={<AutoAwesomeRounded />} onClick={() => requireLogin() && setFeedbackOpen(true)}>
              AI 피드백
            </Button>
            {upcomingOnly ? <Button component={Link} to="/todos" variant="outlined">일정 플래너</Button> : (
              <Button variant="outlined" onClick={() => requireLogin() && setDevelopmentOpen(true)}>
                개발 과제 추가
              </Button>
            )}
          </>
        }
      />
      {feedbackOpen && <TodoFeedbackDialog onClose={() => setFeedbackOpen(false)} onApplied={reload} />}
      {developmentOpen && <DevAssignmentDialog onClose={() => setDevelopmentOpen(false)} onDone={() => navigate('/dev-assignments')} />}

      {!upcomingOnly && <Card sx={{ mb: 1.5, p: 1 }}>
        <Stack direction={{ xs: 'column', sm: 'row' }} gap={1} alignItems={{ xs: 'stretch', sm: 'center' }}
          justifyContent="space-between">
          <ToggleButtonGroup size="small" exclusive value={view} aria-label="할 일 보기" disabled={deleting}
            onChange={(_, value) => {
              if (!value) return
              setView(value)
              showPeriod(anchor)
            }}>
            <ToggleButton value="all">전체 기간</ToggleButton>
            <ToggleButton value="week">주간</ToggleButton>
            <ToggleButton value="month">월간</ToggleButton>
          </ToggleButtonGroup>
          {period && (
            <Stack direction="row" gap={0.5} alignItems="center" justifyContent="space-between">
              <IconButton aria-label="이전 기간" disabled={deleting}
                onClick={() => showPeriod(getPeriod(anchor, view, -1).start)}><ChevronLeftRounded /></IconButton>
              <Typography variant="body2" fontWeight={700} role="status" sx={{
                display: 'grid', placeItems: 'center', alignSelf: 'stretch', lineHeight: 1.2, textAlign: 'center',
              }}>
                {view === 'week'
                  ? `${period.start.slice(0, 4)}년 ${formatDate(period.start)} ~ ${formatDate(period.end)}`
                  : `${period.start.slice(0, 4)}년 ${Number(period.start.slice(5, 7))}월`}
              </Typography>
              <IconButton aria-label="다음 기간" disabled={deleting}
                onClick={() => showPeriod(getPeriod(anchor, view, 1).start)}><ChevronRightRounded /></IconButton>
              <Button size="small" disabled={deleting} onClick={() => showPeriod(todayString())}>
                {view === 'week' ? '이번 주' : '이번 달'}
              </Button>
            </Stack>
          )}
        </Stack>
      </Card>}

      <Card sx={{ mb: 1.5, p: 0.75 }}>
        <Stack direction="row" sx={{ alignItems: 'center', justifyContent: 'space-between', gap: 0.5 }}>
          <Tabs value={filter} onChange={(_, value) => setFilter(value)} aria-label="할 일 상태"
            variant="scrollable" scrollButtons={false}
            sx={{
              minHeight: 42, minWidth: 0,
              '& .MuiTabs-list': { gap: { xs: 0.25, sm: 0.5 } },
              '& .MuiTabs-indicator': { display: 'none' },
              '& .MuiTab-root': { minWidth: 0, minHeight: 42, px: { xs: 0.75, sm: 1.5 }, py: 0.5, borderRadius: 0.75 },
              '& .Mui-selected': { bgcolor: '#e8f4f0', color: 'primary.dark' },
            }}>
            {Object.entries(FILTERS).map(([key, f]) => (
              <Tab key={key} value={key} disabled={deleting} label={
                <Box component="span" sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5 }}>
                  {f.label}
                  {data && <Box component="span" sx={{
                    px: 0.5, borderRadius: 0.5, bgcolor: '#f2f5f5', fontSize: '0.75rem',
                    fontVariantNumeric: 'tabular-nums', fontWeight: 800,
                  }}>{counts[key]}</Box>}
                </Box>
              } />
            ))}
          </Tabs>
          {!isGuest && !selection && (
            <Button size="small" startIcon={<DeleteSweepOutlined />} disabled={counts.all === 0 || loading}
              onClick={() => setSelection(new Set())} sx={{ minHeight: 42, flexShrink: 0, px: { xs: 0.5, sm: 1.5 },
                '& .MuiButton-startIcon': { display: { xs: 'none', sm: 'inline-flex' } } }}>
              선택 삭제
            </Button>
          )}
        </Stack>
      </Card>
      {selection && (
        <Stack direction="row" useFlexGap sx={{
          justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 0.75,
          bgcolor: '#fff4f2', border: '1px solid #f4ddd8', borderRadius: 1, p: 1, mb: 1.5,
        }}>
          <Typography variant="body2" color="error.dark" sx={{ fontWeight: 700, px: 0.5 }} role="status">
            {selectedIds.length}개 선택됨
          </Typography>
          <Stack direction="row" useFlexGap sx={{ flexWrap: 'wrap', gap: 0.5 }}>
            <Button disabled={todos.length === 0 || deleting} onClick={toggleVisibleSelection}>
              {allVisibleSelected ? '현재 탭 선택 해제' : '현재 탭 전체 선택'}
            </Button>
            <Button disabled={deleting} onClick={() => {
              setSelection(null)
              setDeleteError(null)
            }}>취소</Button>
            <Button color="error" variant="contained" disabled={!selectedIds.length || deleting} onClick={() => remove()}>
              삭제
            </Button>
          </Stack>
        </Stack>
      )}

      {deleteError && !detail && <Alert severity="error" sx={{ mb: 2 }}>{deleteError}</Alert>}
      <LoadState loading={loading} error={error} data={data} onRetry={reload} />

      {data && (
        <Card sx={{ px: { xs: 1, md: 1.5 }, py: 0.5 }}>
          {todos.length === 0 ? (
            <EmptyState
              icon={TaskAltOutlined}
              title={isGuest ? '로그인하면 내 할 일을 기록할 수 있어요'
                : upcomingOnly ? '오늘 해야 할 일이 없어요'
                  : period ? '이 기간에 해당하는 할 일이 없어요' : filter === 'held' ? '보류한 할 일이 없어요' : filter === 'doneToday' ? '오늘 완료한 할 일이 없어요' : filter === 'done' ? '완료한 할 일이 없어요' : '할 일이 없어요'}
              description={isGuest ? undefined : period
                ? '주간·월간 보기에는 마감일이 있는 할 일이 표시돼요.'
                : upcomingOnly || filter !== 'open' ? undefined : '위의 할 일 추가 버튼으로 첫 항목을 등록해 보세요.'}
              action={isGuest ? <Button variant="contained" onClick={openLogin}>로그인하고 시작하기</Button> : null}
            />
          ) : (
            todos.map((todo) => (
              <TodoItem key={todo.id} todo={todo} onToggle={toggle} onOpen={() => openDetail(todo.id)}
                onSelect={selection ? () => toggleSelection(todo.id) : undefined}
                selected={selection?.has(todo.id)} selectingDisabled={deleting} detailed />
            ))
          )}
        </Card>
      )}

      {detail && !editing && !isGuest && (
        <TodoDetailDialog
          todo={detail}
          onClose={() => {
            setDeleteError(null)
            setDetailId(null)
          }}
          onEdit={() => setEditing(detail)}
          onDelete={() => remove(detail)}
          onChanged={reload}
          deleting={deleting}
          deleteError={deleteError}
        />
      )}

      {!upcomingOnly && <FoodRewardCard todos={data} />}

      {editing && (
        <TodoFormDialog
          todo={editing.id ? editing : null}
          defaultDueDate={upcomingOnly ? today : ''}
          onClose={() => setEditing(null)}
          onSave={save}
        />
      )}
    </>
  )
}
