import { useState } from 'react'
import ArrowBackRounded from '@mui/icons-material/ArrowBackRounded'
import CodeRounded from '@mui/icons-material/CodeRounded'
import { Alert, Box, Button, Card, Chip, Stack, Typography } from '@mui/material'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { deleteTodo, fetchTodos, setTodoCompleted, updateTodo } from '../api/odyssey.js'
import { useAuth } from '../auth/authContext.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import MarkdownView from '../features/book/MarkdownView.jsx'
import IncidentLoader from '../features/incident/IncidentWorkspace.jsx'
import LinkedIncidents from '../features/incident/LinkedIncidents.jsx'
import { INCIDENT_TITLE_PREFIX } from '../features/incident/incidentMeta.js'
import TodoFormDialog from '../features/todo/TodoFormDialog.jsx'
import useMemberData from '../hooks/useMemberData.js'

const EMPTY_TODOS = []
const LEGACY_SECTIONS = /(^|[.!?]\s+|\n+)(추천 과제|추천 이유|목표|작업 범위|난이도(?:와 예상 시간)?|예상(?: 소요)? 시간|완료 기준)\s*[:：]\s*/gu

/**
 * 이전에 한 문단으로 저장한 메모의 알려진 항목을 제목으로 분리한다.
 * @param {string} memo 원본 메모
 * @returns {string} 상세 화면에서 표시할 문서
 */
function formatAssignmentMemo(memo) {
  if (/^#{1,6}\s+/mu.test(memo)) return memo
  return memo.replace(LEGACY_SECTIONS, (_, prefix, label) =>
    `${prefix.trim()}\n\n### ${label}\n\n`,
  ).trim()
}

/**
 * 개발 과제의 기간, 상태, 작업 정의서를 표시하는 상세 페이지. 정의서 아래에서 그 정의서로 장애 과제를 만들고 오간다.
 * 장애 과제면 정의서 대신 장애 처리 화면(위에 바탕이 된 과제 링크)을 보여 준다.
 * @author seulgae
 * @version 1.2, 과제 정의서 바탕 장애 과제 만들기·연결
 * @see DevAssignmentsPage
 */
export default function DevAssignmentDetailPage() {
  const { todoId } = useParams()
  const navigate = useNavigate()
  const { openLogin } = useAuth()
  const { data, error, loading, reload, isGuest } = useMemberData(fetchTodos, EMPTY_TODOS)
  const todo = data?.find((item) => item.developmentAssignment && String(item.id) === todoId)
  const [editing, setEditing] = useState(false)
  const [busy, setBusy] = useState(false)
  const [actionError, setActionError] = useState('')

  /**
   * 과제 변경을 실행하고 실패할 경우 상세 화면에 표시한다.
   * @param {() => Promise<unknown>} action 저장 또는 삭제 요청
   */
  const change = async (action) => {
    setBusy(true)
    setActionError('')
    try {
      await action()
    } catch (problem) {
      setActionError(problem.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <Button component={Link} to="/dev-assignments" startIcon={<ArrowBackRounded />} sx={{ mb: 1 }}>
        개발 과제 목록
      </Button>
      <PageHeader icon={CodeRounded} title={todo?.title ?? '개발 과제 상세'} />
      <LoadState data={data} error={error} loading={loading} onRetry={reload} />
      {data && !todo && (
        <Card>
          <EmptyState icon={CodeRounded} title={isGuest ? '로그인하면 과제 상세를 볼 수 있어요' : '개발 과제를 찾을 수 없어요'}
            action={isGuest && <Button onClick={openLogin}>로그인</Button>} />
        </Card>
      )}
      {todo && (
        <Stack spacing={2}>
          {actionError && <Alert severity="error">{actionError}</Alert>}
          <Card component="section" aria-label="과제 정보" sx={{ p: { xs: 2, sm: 3 } }}>
            <Stack direction="row" sx={{ gap: 1, flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between' }}>
              <Box>
                <Typography variant="body2" color="text.secondary">과제 기간</Typography>
                <Typography sx={{ fontWeight: 700 }}>
                  {[todo.startDate !== todo.dueDate && todo.startDate, todo.dueDate].filter(Boolean).join(' ~ ') || '기간 미정'}
                </Typography>
              </Box>
              <Chip label={todo.completed ? '완료' : '진행 중'} color={todo.completed ? 'success' : 'default'} />
            </Stack>
          </Card>
          {todo.title.startsWith(INCIDENT_TITLE_PREFIX) ? <IncidentLoader todoId={todo.id} onCompleted={reload} /> : (
            <>
              <Card component="section" aria-labelledby="assignment-spec-title" sx={{ p: { xs: 2, sm: 3 } }}>
                <Typography id="assignment-spec-title" component="h2" variant="h6" sx={{ mb: 2 }}>과제 정의서</Typography>
                {todo.memo ? <MarkdownView source={formatAssignmentMemo(todo.memo)} />
                  : <Typography variant="body2" color="text.secondary">아직 작성한 정의서가 없어요.</Typography>}
              </Card>
              {!isGuest && <LinkedIncidents assignment={{ id: todo.id, title: todo.title }} />}
            </>
          )}
          <Stack direction="row" sx={{ gap: 1, flexWrap: 'wrap', justifyContent: 'flex-end' }}>
            <Button color="error" disabled={busy} onClick={() => {
              if (window.confirm('이 개발 과제를 삭제할까요?')) void change(async () => {
                await deleteTodo(todo.id)
                navigate('/dev-assignments', { replace: true })
              })
            }}>삭제</Button>
            <Button variant="outlined" disabled={busy} onClick={() => setEditing(true)}>수정</Button>
            <Button variant="contained" disabled={busy} onClick={() => change(async () => {
              await setTodoCompleted(todo.id, !todo.completed)
              reload()
            })}>{todo.completed ? '완료 취소' : '완료 처리'}</Button>
          </Stack>
          {editing && <TodoFormDialog todo={todo} onClose={() => setEditing(false)} onSave={async (form) => {
            await updateTodo(todo.id, form)
            setEditing(false)
            reload()
          }} />}
        </Stack>
      )}
    </>
  )
}
