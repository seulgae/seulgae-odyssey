import ChevronRightRounded from '@mui/icons-material/ChevronRightRounded'
import DoneAllRounded from '@mui/icons-material/DoneAllRounded'
import EventBusyOutlined from '@mui/icons-material/EventBusyOutlined'
import TaskAltOutlined from '@mui/icons-material/TaskAltOutlined'
import TodayOutlined from '@mui/icons-material/TodayOutlined'
import WorkOutlineOutlined from '@mui/icons-material/WorkOutlineOutlined'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Chip from '@mui/material/Chip'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { Link as RouterLink } from 'react-router-dom'
import { fetchDashboard, fetchTodos, setTodoCompleted } from '../api/odyssey.js'
import { tokens } from '../app/theme.js'
import { useAuth } from '../auth/authContext.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import SummaryCard from '../components/common/SummaryCard.jsx'
import DeadlineCalendar from '../features/calendar/DeadlineCalendar.jsx'
import { JOB_STATUS, JOB_STATUS_KEYS } from '../features/job/jobMeta.js'
import TodoItem from '../features/todo/TodoItem.jsx'
import useMemberData from '../hooks/useMemberData.js'
import { formatDate } from '../utils/date.js'

// 로그인 전(둘러보기)에 보여줄 빈 대시보드
const EMPTY_DASHBOARD = {
  todo: { openCount: 0, dueTodayCount: 0, overdueCount: 0, heldCount: 0, completedCount: 0 },
  upcomingTodos: [],
}
const EMPTY_TODOS = []

/**
 * 대시보드의 목록을 제목 및 전체 보기 링크와 함께 표시한다.
 * @author seulgae
 * @version 1.0, 목록 제목의 가독성 개선
 * @see DashboardPage
 */
function Section({ title, to, children }) {
  return (
    <Card sx={{ p: { xs: 2, md: 2.5 }, height: '100%' }}>
      <Stack direction="row" sx={{ alignItems: 'center', mb: 1 }}>
        <Typography variant="h6" component="h2" sx={{ fontSize: 18 }}>
          {title}
        </Typography>
        <Button
          component={RouterLink}
          to={to}
          size="small"
          endIcon={<ChevronRightRounded />}
          sx={{ ml: 'auto', color: 'text.secondary' }}
        >
          전체 보기
        </Button>
      </Stack>
      {children}
    </Card>
  )
}

/**
 * 할 일과 회사 지원 현황, 마감 달력을 한눈에 보여준다.
 * @author seulgae
 * @version 1.3, 회사 지원 현황 요약 추가
 * @see DeadlineCalendar
 */
export default function DashboardPage() {
  const { member, openLogin } = useAuth()
  const { data, error, loading, reload, isGuest } = useMemberData(fetchDashboard, EMPTY_DASHBOARD)
  const { data: calendarTodos, error: calendarError, reload: reloadCalendar } = useMemberData(fetchTodos, EMPTY_TODOS)
  const guestAction = isGuest ? <Button variant="outlined" size="small" onClick={openLogin}>로그인하고 시작하기</Button> : null
  const recentJobs = isGuest ? [] : data?.recentJobApplications ?? []
  const jobCounts = isGuest ? {} : data?.jobStatusCounts ?? {}

  /**
   * 할 일의 완료 상태를 저장한 뒤 요약과 달력을 갱신한다.
   * @param {object} todo 상태를 바꿀 할 일
   * @param {boolean} completed 변경할 완료 여부
   */
  const toggleTodo = async (todo, completed) => {
    await setTodoCompleted(todo.id, completed)
    reload()
    reloadCalendar()
  }

  return (
    <Stack spacing={{ xs: 2.5, md: 3 }} sx={{
      fontVariantNumeric: 'tabular-nums',
      '& .MuiTypography-body2': { fontSize: '0.9375rem', lineHeight: 1.6 },
      '& .MuiTypography-caption': { fontSize: '0.875rem', lineHeight: 1.5 },
    }}>
      <Card component="section" aria-labelledby="dashboard-heading" sx={{
        display: 'flex',
        alignItems: 'center',
        minHeight: { xs: 142, sm: 174, md: 190 },
        p: { xs: 2.5, sm: 4, md: 4.5 },
        color: '#f5f9fd',
        bgcolor: tokens.navy,
        borderColor: tokens.navy,
        backgroundImage: {
          xs: 'linear-gradient(90deg, #14273cee 0%, #14273cb8 58%, #14273c1a 100%), url("/images/odyssey-harbor.webp")',
          sm: 'linear-gradient(90deg, #14273c99 0%, #14273c33 70%, transparent 100%), url("/images/odyssey-harbor.webp")',
        },
        backgroundSize: 'cover',
        backgroundPosition: { xs: '64% 51%', sm: 'center 52%' },
      }}>
        <Box sx={{ maxWidth: { xs: '84%', sm: '70%' }, overflowWrap: 'anywhere' }}>
          <Typography id="dashboard-heading" component="h1" sx={{
            fontSize: { xs: '1.5rem', sm: '2rem', md: '2.5rem' },
            fontWeight: 750,
            letterSpacing: '-0.045em',
            lineHeight: 1.17,
            wordBreak: 'keep-all',
          }}>
            {member?.nickname ? `${member.nickname}님의 오디세이 현황` : '나의 오디세이 현황'}
          </Typography>
          <Typography sx={{ mt: 1, color: '#d3e3f3', fontSize: { xs: '0.875rem', md: '1rem' }, wordBreak: 'keep-all' }}>
            {isGuest ? '로그인하면 내 기록과 마감 일정을 볼 수 있어요.' : '내 항구를 찾는 그날까지.'}
          </Typography>
        </Box>
      </Card>

      <LoadState loading={loading} error={error} data={data} onRetry={reload} />

      {data && (
        <>
          {/* 요약 카드: 모바일은 세로로 한 줄씩, sm 2열, lg 4열 */}
          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, 1fr)', lg: 'repeat(4, 1fr)' },
              gap: { xs: 1.5, md: 2.5 },
            }}
          >
            <SummaryCard
              tone="teal"
              icon={TaskAltOutlined}
              to="/todos"
              value={data.todo.openCount}
              unit="개"
              title="남은 할 일"
              caption={`오늘 마감 ${data.todo.dueTodayCount} · 보류 ${data.todo.heldCount}`}
            />
            <SummaryCard
              tone="violet"
              icon={TodayOutlined}
              to="/today-todos"
              value={data.todo.dueTodayCount}
              unit="개"
              title="오늘 마감"
              caption="오늘 끝내야 할 일"
            />
            <SummaryCard
              tone="navy"
              icon={EventBusyOutlined}
              to="/today-todos"
              value={data.todo.overdueCount}
              unit="개"
              title="기한 지난 할 일"
              caption="마감일이 지났지만 아직 못 끝낸 일"
            />
            <SummaryCard
              tone="light"
              icon={DoneAllRounded}
              to="/todos"
              value={data.todo.completedCount}
              unit="개"
              title="끝낸 할 일"
              caption="지금까지 완료한 할 일"
            />
          </Box>

          <Section title="다가오는 할 일" to="/todos">
            {data.upcomingTodos.length === 0 ? (
              <EmptyState compact icon={TaskAltOutlined} title={isGuest ? '로그인하면 내 할 일이 여기에 보여요' : '남은 할 일이 없어요'} action={guestAction} />
            ) : (
              data.upcomingTodos.map((todo) => <TodoItem key={todo.id} todo={todo} onToggle={toggleTodo} />)
            )}
          </Section>

          <Section title="회사 지원 현황" to="/jobs">
            {recentJobs.length > 0 ? (
              <>
                <Box sx={{
                  display: 'grid', gridTemplateColumns: { xs: 'repeat(3, minmax(0, 1fr))', sm: 'repeat(6, minmax(0, 1fr))' },
                  gap: 1, mb: 1,
                }}>
                  {JOB_STATUS_KEYS.map((status) => (
                    <Box key={status} sx={{ p: 1, bgcolor: tokens.surfaceSoft, borderRadius: 1, textAlign: 'center' }}>
                      <Typography sx={{ fontSize: '1.25rem', fontWeight: 750 }}>{jobCounts[status] ?? 0}</Typography>
                      <Typography variant="caption" color="text.secondary">{JOB_STATUS[status].label}</Typography>
                    </Box>
                  ))}
                </Box>
                <Stack divider={<Box sx={{ borderBottom: `1px solid ${tokens.line}` }} />}>
                  {recentJobs.map((job) => {
                    const details = [job.positionTitle, job.appliedDate && `${formatDate(job.appliedDate)} 지원`]
                      .filter(Boolean).join(' · ')
                    return (
                      <Stack key={job.id} direction="row" spacing={1.5} sx={{ py: 1.25, alignItems: 'center' }}>
                        <Box sx={{ flex: 1, minWidth: 0 }}>
                          <Typography variant="body2" sx={{ fontWeight: 700 }} noWrap>{job.companyName}</Typography>
                          {details && <Typography variant="caption" color="text.secondary" component="p" noWrap>{details}</Typography>}
                        </Box>
                        <Chip size="small" label={JOB_STATUS[job.status].label} color={JOB_STATUS[job.status].color} />
                      </Stack>
                    )
                  })}
                </Stack>
              </>
            ) : (
              <EmptyState compact icon={WorkOutlineOutlined}
                title={isGuest ? '로그인하면 지원 현황이 여기에 보여요' : '기록한 지원 내역이 없어요'}
                action={guestAction} />
            )}
          </Section>

          <DeadlineCalendar
            todos={isGuest ? EMPTY_TODOS : calendarTodos ?? EMPTY_TODOS}
            todosError={calendarError}
            onRetryTodos={reloadCalendar}
          />
        </>
      )}
    </Stack>
  )
}
