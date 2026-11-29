import CodeRounded from '@mui/icons-material/CodeRounded'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { Link } from 'react-router-dom'
import { fetchTodos } from '../api/odyssey.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import useMemberData from '../hooks/useMemberData.js'

const EMPTY_TODOS = []

/**
 * 개발 과제 등록 팝업에서 가져온 할 일만 보여준다.
 * @author seulgae
 * @version 1.0, 개발 과제 목록과 기간 표시 추가
 * @see "DevAssignmentDialog"
 */
export default function DevAssignmentsPage() {
  const { data, error, loading, reload, isGuest } = useMemberData(fetchTodos, EMPTY_TODOS)
  const items = (data ?? EMPTY_TODOS).filter((todo) => todo.developmentAssignment)

  return (
    <>
      <PageHeader icon={CodeRounded} title="개발 과제" />
      <LoadState data={data} error={error} loading={loading} onRetry={reload} />
      {data && items.length === 0 && (
        <Card>
          <EmptyState icon={CodeRounded} title={isGuest ? '로그인하면 개발 과제를 볼 수 있어요' : '등록한 개발 과제가 없어요'}
            action={<Button component={Link} to="/todos">해야 할 일로 이동</Button>} />
        </Card>
      )}
      <Stack spacing={1.25}>
        {items.map((todo) => (
          <Card key={todo.id} sx={{ p: 2 }}>
            <Button component={Link} to={`/dev-assignments/${todo.id}`} sx={{ textAlign: 'left', minWidth: 0, overflowWrap: 'anywhere' }}>
              {todo.title}
            </Button>
            <Typography variant="body2" color="text.secondary" sx={{ px: 1 }}>
              {[todo.startDate !== todo.dueDate && todo.startDate, todo.dueDate].filter(Boolean).join(' ~ ')}
              {todo.completed ? ' · 완료' : ''}
            </Typography>
          </Card>
        ))}
      </Stack>
    </>
  )
}
