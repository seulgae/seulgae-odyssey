import { useState } from 'react'
import DeleteSweepOutlined from '@mui/icons-material/DeleteSweepOutlined'
import TaskAltOutlined from '@mui/icons-material/TaskAltOutlined'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Stack from '@mui/material/Stack'
import Tab from '@mui/material/Tab'
import Tabs from '@mui/material/Tabs'
import { createTodo, deleteSelectedTodos, deleteTodo, fetchTodos, setTodoCompleted, updateTodo } from '../api/odyssey.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import TodoCalendar from '../features/todo/TodoCalendar.jsx'
import TodoDetailDialog from '../features/todo/TodoDetailDialog.jsx'
import TodoFormDialog from '../features/todo/TodoFormDialog.jsx'
import TodoItem from '../features/todo/TodoItem.jsx'
import { useAuth } from '../auth/authContext.js'
import useMemberData from '../hooks/useMemberData.js'

const FILTERS = {
  open: { label: '진행 중', match: (todo) => !todo.completed },
  done: { label: '완료', match: (todo) => todo.completed },
  all: { label: '전체', match: () => true },
}

// 로그인 전(둘러보기)에는 서버에 요청하지 않고 빈 목록을 보여준다.
const EMPTY_LIST = []

/**
 * 할 일 목록과 상태 필터를 보여주고 상세 조회, 등록, 수정을 연결한다.
 * @author seulgae
 * @version 1.0, 완료와 별개의 선택 삭제 및 마감 달력 추가
 * @see TodoDetailDialog
 */
export default function TodosPage() {
  const { requireLogin, openLogin } = useAuth()
  const { data, error, loading, reload, isGuest } = useMemberData(fetchTodos, EMPTY_LIST)
  const [filter, setFilter] = useState('open')
  const [view, setView] = useState('list')
  const [selection, setSelection] = useState(null)
  const [detailId, setDetailId] = useState(null)
  const [editing, setEditing] = useState(null) // null: 닫힘, {}: 새로 추가, todo: 수정
  const [deleting, setDeleting] = useState(false)
  const [deleteError, setDeleteError] = useState(null)

  const todos = (data ?? []).filter(FILTERS[filter].match)
  const selectedIds = selection ? (data ?? []).filter(({ id }) => selection.has(id)).map(({ id }) => id) : []
  const allVisibleSelected = todos.length > 0 && todos.every(({ id }) => selection?.has(id))
  const detail = data?.find(({ id }) => id === detailId)
  const counts = Object.fromEntries(
    Object.entries(FILTERS).map(([key, f]) => [key, (data ?? []).filter(f.match).length]),
  )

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

  return (
    <>
      <PageHeader
        title="해야 할 일"
        description="마감일이 가까운 순서로 보여줍니다."
        addLabel="할 일 추가"
        onAdd={() => requireLogin() && setEditing({})}
      />

      <Tabs value={view} onChange={(_, value) => {
        setView(value)
        setSelection(null)
        setDeleteError(null)
      }} aria-label="할 일 보기 방식" sx={{ mb: 2 }}>
        <Tab value="list" label="목록" disabled={deleting} />
        <Tab value="calendar" label="달력" disabled={deleting} />
      </Tabs>

      {view === 'list' && (
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1} sx={{ mb: 2, alignItems: { xs: 'stretch', sm: 'center' } }}>
          <Tabs value={filter} onChange={(_, value) => setFilter(value)} aria-label="할 일 상태" sx={{ flex: 1, minWidth: 0 }}>
            {Object.entries(FILTERS).map(([key, f]) => (
              <Tab key={key} value={key} label={`${f.label} ${data ? counts[key] : ''}`} disabled={deleting} />
            ))}
          </Tabs>
          {!isGuest && (selection ? (
            <Stack direction="row" useFlexGap sx={{ justifyContent: 'flex-end', flexWrap: 'wrap', gap: 0.5 }}>
              <Button disabled={todos.length === 0 || deleting} onClick={toggleVisibleSelection}>
                {allVisibleSelected ? '이 목록 선택 해제' : '이 목록 전체 선택'}
              </Button>
              <Button disabled={deleting} onClick={() => {
                setSelection(null)
                setDeleteError(null)
              }}>취소</Button>
              <Button color="error" variant="contained" disabled={!selectedIds.length || deleting} onClick={() => remove()}>
                선택 삭제 ({selectedIds.length})
              </Button>
            </Stack>
        ) : (
          <Button startIcon={<DeleteSweepOutlined />} disabled={counts.all === 0 || loading}
            onClick={() => setSelection(new Set())} sx={{ alignSelf: { xs: 'flex-end', sm: 'center' } }}>
            선택 삭제
          </Button>
        ))}
      </Stack>
      )}

      {deleteError && !detail && <Alert severity="error" sx={{ mb: 2 }}>{deleteError}</Alert>}
      <LoadState loading={loading} error={error} data={data} onRetry={reload} />

      {view === 'calendar' && data && <TodoCalendar todos={isGuest ? EMPTY_LIST : data} onOpenTodo={openDetail} />}
      {view === 'list' && data && (
        <Card sx={{ px: { xs: 1, md: 2 }, py: 0.5 }}>
          {todos.length === 0 ? (
            <EmptyState
              icon={TaskAltOutlined}
              title={isGuest ? '로그인하면 내 할 일을 기록할 수 있어요' : filter === 'done' ? '완료한 할 일이 없어요' : '할 일이 없어요'}
              description={isGuest || filter === 'done' ? undefined : '오른쪽 아래 + 버튼으로 추가해 보세요.'}
              action={isGuest ? <Button variant="contained" onClick={openLogin}>로그인하고 시작하기</Button> : null}
            />
          ) : (
            todos.map((todo) => (
              <TodoItem key={todo.id} todo={todo} onToggle={toggle} onOpen={() => openDetail(todo.id)}
                onSelect={selection ? () => toggleSelection(todo.id) : undefined}
                selected={selection?.has(todo.id)} selectingDisabled={deleting} />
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
          deleting={deleting}
          deleteError={deleteError}
        />
      )}

      {editing && (
        <TodoFormDialog
          todo={editing.id ? editing : null}
          onClose={() => setEditing(null)}
          onSave={save}
        />
      )}
    </>
  )
}
