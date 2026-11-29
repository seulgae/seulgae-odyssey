import { useState } from 'react'
import DeleteSweepOutlined from '@mui/icons-material/DeleteSweepOutlined'
import TaskAltOutlined from '@mui/icons-material/TaskAltOutlined'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Stack from '@mui/material/Stack'
import Tab from '@mui/material/Tab'
import Tabs from '@mui/material/Tabs'
import Typography from '@mui/material/Typography'
import { useSearchParams } from 'react-router-dom'
import { createTodo, deleteSelectedTodos, deleteTodo, fetchTodos, setTodoCompleted, updateTodo } from '../api/odyssey.js'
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
 * @version 1.0, 상태 탭과 삭제 선택 도구를 구분하고 할 일 목록 배치 개선
 * @see TodoDetailDialog
 */
export default function TodosPage() {
  const { requireLogin, openLogin } = useAuth()
  const { data, error, loading, reload, isGuest } = useMemberData(fetchTodos, EMPTY_LIST)
  const [searchParams, setSearchParams] = useSearchParams()
  const [filter, setFilter] = useState('open')
  const [selection, setSelection] = useState(null)
  const [editing, setEditing] = useState(null) // null: 닫힘, {}: 새로 추가, todo: 수정
  const [deleting, setDeleting] = useState(false)
  const [deleteError, setDeleteError] = useState(null)

  const todos = (data ?? []).filter(FILTERS[filter].match)
  const selectedIds = selection ? (data ?? []).filter(({ id }) => selection.has(id)).map(({ id }) => id) : []
  const allVisibleSelected = todos.length > 0 && todos.every(({ id }) => selection?.has(id))
  const detailId = searchParams.get('todo')
  const detail = data?.find(({ id }) => String(id) === detailId)
  const counts = Object.fromEntries(
    Object.entries(FILTERS).map(([key, f]) => [key, (data ?? []).filter(f.match).length]),
  )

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

  return (
    <>
      <PageHeader
        title="해야 할 일"
        icon={TaskAltOutlined}
        description="마감일이 가까운 순서로 정리했어요."
        addLabel="할 일 추가"
        onAdd={() => requireLogin() && setEditing({})}
      />

      <Card sx={{ mb: 1.5, p: 0.75 }}>
        <Stack direction="row" sx={{ alignItems: 'center', justifyContent: 'space-between', gap: 0.5 }}>
          <Tabs value={filter} onChange={(_, value) => setFilter(value)} aria-label="할 일 상태"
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
              title={isGuest ? '로그인하면 내 할 일을 기록할 수 있어요' : filter === 'done' ? '완료한 할 일이 없어요' : '할 일이 없어요'}
              description={isGuest || filter === 'done' ? undefined : '위의 할 일 추가 버튼으로 첫 항목을 등록해 보세요.'}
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
