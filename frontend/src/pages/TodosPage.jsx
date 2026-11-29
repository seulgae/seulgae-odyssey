import { useState } from 'react'
import DeleteSweepOutlined from '@mui/icons-material/DeleteSweepOutlined'
import TaskAltOutlined from '@mui/icons-material/TaskAltOutlined'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Stack from '@mui/material/Stack'
import Tab from '@mui/material/Tab'
import Tabs from '@mui/material/Tabs'
import { createTodo, deleteCompletedTodos, deleteTodo, fetchTodos, setTodoCompleted, updateTodo } from '../api/odyssey.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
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
 * @version 1.0, 완료한 할 일 일괄 삭제 및 상세에서 개별 삭제
 * @see TodoDetailDialog
 */
export default function TodosPage() {
  const { requireLogin, openLogin } = useAuth()
  const { data, error, loading, reload, isGuest } = useMemberData(fetchTodos, EMPTY_LIST)
  const [filter, setFilter] = useState('open')
  const [detailId, setDetailId] = useState(null)
  const [editing, setEditing] = useState(null) // null: 닫힘, {}: 새로 추가, todo: 수정
  const [deleting, setDeleting] = useState(false)
  const [deleteError, setDeleteError] = useState(null)

  const todos = (data ?? []).filter(FILTERS[filter].match)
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
   * @param {object} [todo] 상세에서 선택한 할 일. 생략하면 완료한 할 일을 일괄 삭제한다.
   */
  const remove = async (todo) => {
    const message = todo
      ? `'${todo.title}' 할 일을 삭제할까요? 되돌릴 수 없습니다.`
      : '완료한 할 일을 모두 삭제할까요? 되돌릴 수 없습니다.'
    if (!window.confirm(message)) return

    setDeleting(true)
    setDeleteError(null)
    try {
      if (todo) await deleteTodo(todo.id)
      else await deleteCompletedTodos()
      setDetailId(null)
      reload()
    } catch (error) {
      setDeleteError(error.message)
    } finally {
      setDeleting(false)
    }
  }

  return (
    <>
      <PageHeader
        title="해야 할 일"
        description="마감일이 가까운 순서로 보여줍니다."
        addLabel="할 일 추가"
        onAdd={() => requireLogin() && setEditing({})}
      />

      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1} sx={{ mb: 2, alignItems: { xs: 'stretch', sm: 'center' } }}>
        <Tabs value={filter} onChange={(_, value) => setFilter(value)} sx={{ flex: 1, minWidth: 0 }}>
          {Object.entries(FILTERS).map(([key, f]) => (
            <Tab key={key} value={key} label={`${f.label} ${data ? counts[key] : ''}`} />
          ))}
        </Tabs>
        {!isGuest && (
          <Button
            color="error"
            startIcon={<DeleteSweepOutlined />}
            disabled={counts.done === 0 || deleting || loading}
            onClick={() => remove()}
            sx={{ alignSelf: { xs: 'flex-end', sm: 'center' }, flexShrink: 0 }}
          >
            완료 항목 전체 삭제
          </Button>
        )}
      </Stack>

      {deleteError && !detail && <Alert severity="error" sx={{ mb: 2 }}>{deleteError}</Alert>}
      <LoadState loading={loading} error={error} data={data} onRetry={reload} />

      {data && (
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
              <TodoItem key={todo.id} todo={todo} onToggle={toggle} onOpen={() => {
                setDeleteError(null)
                setDetailId(todo.id)
              }} />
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
