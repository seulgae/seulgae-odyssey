import { useState } from 'react'
import TaskAltOutlined from '@mui/icons-material/TaskAltOutlined'
import Card from '@mui/material/Card'
import Tab from '@mui/material/Tab'
import Tabs from '@mui/material/Tabs'
import { createTodo, deleteTodo, fetchTodos, setTodoCompleted, updateTodo } from '../api/odyssey.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import TodoFormDialog from '../features/todo/TodoFormDialog.jsx'
import TodoItem from '../features/todo/TodoItem.jsx'
import Button from '@mui/material/Button'
import { useAuth } from '../auth/authContext.js'
import useMemberData from '../hooks/useMemberData.js'

const FILTERS = {
  open: { label: '진행 중', match: (todo) => !todo.completed },
  done: { label: '완료', match: (todo) => todo.completed },
  all: { label: '전체', match: () => true },
}

// 로그인 전(둘러보기)에는 서버에 요청하지 않고 빈 목록을 보여준다.
const EMPTY_LIST = []

export default function TodosPage() {
  const { requireLogin, openLogin } = useAuth()
  const { data, error, loading, reload, isGuest } = useMemberData(fetchTodos, EMPTY_LIST)
  const [filter, setFilter] = useState('open')
  const [editing, setEditing] = useState(null) // null: 닫힘, {}: 새로 추가, todo: 수정

  const todos = (data ?? []).filter(FILTERS[filter].match)
  const counts = Object.fromEntries(
    Object.entries(FILTERS).map(([key, f]) => [key, (data ?? []).filter(f.match).length]),
  )

  const toggle = async (todo, completed) => {
    await setTodoCompleted(todo.id, completed)
    reload()
  }

  const save = async (form) => {
    if (editing.id) await updateTodo(editing.id, form)
    else await createTodo(form)
    setEditing(null)
    reload()
  }

  const remove = async () => {
    await deleteTodo(editing.id)
    setEditing(null)
    reload()
  }

  return (
    <>
      <PageHeader
        title="해야 할 일"
        description="마감일이 가까운 순서로 보여줍니다."
        addLabel="할 일 추가"
        onAdd={() => requireLogin() && setEditing({})}
      />

      <Tabs value={filter} onChange={(_, value) => setFilter(value)} sx={{ mb: 2 }}>
        {Object.entries(FILTERS).map(([key, f]) => (
          <Tab key={key} value={key} label={`${f.label} ${data ? counts[key] : ''}`} />
        ))}
      </Tabs>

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
            todos.map((todo) => <TodoItem key={todo.id} todo={todo} onToggle={toggle} onEdit={setEditing} />)
          )}
        </Card>
      )}

      {editing && (
        <TodoFormDialog
          todo={editing.id ? editing : null}
          onClose={() => setEditing(null)}
          onSave={save}
          onDelete={remove}
        />
      )}
    </>
  )
}
