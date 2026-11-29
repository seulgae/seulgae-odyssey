import ChevronRightRounded from '@mui/icons-material/ChevronRightRounded'
import MenuBookOutlined from '@mui/icons-material/MenuBookOutlined'
import TaskAltOutlined from '@mui/icons-material/TaskAltOutlined'
import WorkOutlineOutlined from '@mui/icons-material/WorkOutlineOutlined'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import LinearProgress from '@mui/material/LinearProgress'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { alpha } from '@mui/material/styles'
import { Link as RouterLink } from 'react-router-dom'
import { fetchDashboard, fetchTodos, setTodoCompleted } from '../api/odyssey.js'
import { tokens } from '../app/theme.js'
import { useAuth } from '../auth/authContext.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import SummaryCard from '../components/common/SummaryCard.jsx'
import DeadlineCalendar from '../features/calendar/DeadlineCalendar.jsx'
import { ACTIVE_JOB_STATUSES, JOB_STATUS, JOB_STATUS_KEYS } from '../features/job/jobMeta.js'
import JobStatusChip from '../features/job/JobStatusChip.jsx'
import TodoItem from '../features/todo/TodoItem.jsx'
import useMemberData from '../hooks/useMemberData.js'
import { formatDate } from '../utils/date.js'

// 로그인 전(둘러보기)에 보여줄 빈 대시보드
const EMPTY_DASHBOARD = {
  todo: { openCount: 0, dueTodayCount: 0, overdueCount: 0, completedCount: 0 },
  upcomingTodos: [],
  study: { totalCount: 0, inProgressCount: 0, completedCount: 0, averageProgress: 0 },
  activeStudies: [],
  jobStatusCounts: {},
  recentJobApplications: [],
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
 * 오늘의 할 일과 학습 진도, 지원 현황을 한눈에 보여준다.
 * @author seulgae
 * @version 1.0, 할 일과 학습 목록 아래에 마감 달력 배치
 * @see DeadlineCalendar
 */
export default function DashboardPage() {
  const { openLogin } = useAuth()
  const { data, error, loading, reload, isGuest } = useMemberData(fetchDashboard, EMPTY_DASHBOARD)
  const { data: calendarTodos, error: calendarError, reload: reloadCalendar } = useMemberData(fetchTodos, EMPTY_TODOS)
  const guestAction = isGuest ? <Button variant="outlined" size="small" onClick={openLogin}>로그인하고 시작하기</Button> : null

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

  const jobCounts = data?.jobStatusCounts ?? {}
  const activeJobs = ACTIVE_JOB_STATUSES.reduce((sum, key) => sum + (jobCounts[key] ?? 0), 0)
  const totalJobs = JOB_STATUS_KEYS.reduce((sum, key) => sum + (jobCounts[key] ?? 0), 0)

  return (
    <Stack spacing={{ xs: 2.5, md: 3 }} sx={{
      fontVariantNumeric: 'tabular-nums',
      '& .MuiTypography-body2': { fontSize: '0.9375rem', lineHeight: 1.6 },
      '& .MuiTypography-caption': { fontSize: '0.875rem', lineHeight: 1.5 },
    }}>
      {isGuest && (
        <Card sx={{ p: { xs: 2, md: 2.5 }, display: 'flex', alignItems: 'center', gap: 2, flexWrap: 'wrap',
          bgcolor: alpha(tokens.accent, 0.06), borderColor: alpha(tokens.accent, 0.25) }}>
          <Box sx={{ flex: 1, minWidth: 200 }}>
            <Typography sx={{ fontWeight: 700 }}>둘러보는 중이에요</Typography>
            <Typography variant="body2" color="text.secondary">
              로그인하면 할 일·학습 진도·지원 현황이 여기에 모여요.
            </Typography>
          </Box>
          <Button variant="contained" onClick={openLogin}>로그인</Button>
        </Card>
      )}

      <LoadState loading={loading} error={error} data={data} onRetry={reload} />

      {data && (
        <>
          {/* 요약 카드: 모바일은 세로로 한 줄씩, sm 이상은 3열 */}
          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', sm: 'repeat(3, 1fr)' },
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
              caption={`오늘 마감 ${data.todo.dueTodayCount} · 기한 지남 ${data.todo.overdueCount}`}
            />
            <SummaryCard
              tone="navy"
              icon={MenuBookOutlined}
              to="/studies"
              value={data.study.averageProgress}
              unit="%"
              title="평균 학습 진도"
              caption={`진행 중 ${data.study.inProgressCount} · 완료 ${data.study.completedCount}`}
            />
            <SummaryCard
              tone="light"
              icon={WorkOutlineOutlined}
              to="/jobs"
              value={activeJobs}
              unit="건"
              title="결과 기다리는 지원"
              caption={`전체 ${totalJobs} · 최종 합격 ${jobCounts.OFFER ?? 0}`}
            />
          </Box>

          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '7fr 5fr' }, gap: { xs: 2, md: 2.5 } }}>
            <Section title="다가오는 할 일" to="/todos">
              {data.upcomingTodos.length === 0 ? (
                <EmptyState compact icon={TaskAltOutlined} title={isGuest ? '로그인하면 내 할 일이 여기에 보여요' : '남은 할 일이 없어요'} action={guestAction} />
              ) : (
                data.upcomingTodos.map((todo) => <TodoItem key={todo.id} todo={todo} onToggle={toggleTodo} />)
              )}
            </Section>

            <Section title="진행 중인 학습" to="/studies">
              {data.activeStudies.length === 0 ? (
                <EmptyState compact icon={MenuBookOutlined} title={isGuest ? '로그인하면 학습 진도가 여기에 보여요' : '진행 중인 학습이 없어요'} />
              ) : (
                <Stack spacing={2} sx={{ pt: 0.5 }}>
                  {data.activeStudies.map((study) => (
                    <Box key={study.id}>
                      <Stack direction="row" sx={{ justifyContent: 'space-between', mb: 0.75, gap: 1 }}>
                        <Typography variant="body2" sx={{ fontWeight: 600 }} noWrap>
                          {study.title}
                        </Typography>
                        <Typography variant="body2" color="primary" sx={{ fontWeight: 800, flexShrink: 0 }}>
                          {study.progressPercent}%
                        </Typography>
                      </Stack>
                      <LinearProgress variant="determinate" value={study.progressPercent} />
                      <Typography variant="caption" color="text.secondary">
                        {study.currentAmount} / {study.totalAmount} {study.unit}
                      </Typography>
                    </Box>
                  ))}
                </Stack>
              )}
            </Section>
          </Box>

          <DeadlineCalendar
            todos={isGuest ? EMPTY_TODOS : calendarTodos ?? EMPTY_TODOS}
            todosError={calendarError}
            onRetryTodos={reloadCalendar}
          />

          <Section title="회사 지원 현황" to="/jobs">
            <Box
              sx={{
                display: 'grid',
                gridTemplateColumns: { xs: 'repeat(3, 1fr)', md: 'repeat(6, 1fr)' },
                gap: 1,
                mb: 2,
              }}
            >
              {JOB_STATUS_KEYS.map((key) => (
                <Box
                  key={key}
                  sx={{
                    p: 1.5,
                    borderRadius: `${tokens.radiusBlock}px`,
                    bgcolor: ACTIVE_JOB_STATUSES.includes(key) ? alpha(tokens.accent, 0.08) : tokens.surfaceSoft,
                    textAlign: 'center',
                  }}
                >
                  <Typography sx={{ fontSize: 22, fontWeight: 800, lineHeight: 1.2 }}>{jobCounts[key] ?? 0}</Typography>
                  <Typography variant="caption" color="text.secondary">
                    {JOB_STATUS[key].label}
                  </Typography>
                </Box>
              ))}
            </Box>
            {data.recentJobApplications.length === 0 ? (
              <EmptyState compact icon={WorkOutlineOutlined} title={isGuest ? '로그인하면 지원 현황이 여기에 보여요' : '아직 기록한 지원 내역이 없어요'} />
            ) : (
              <Stack divider={<Box sx={{ borderBottom: `1px solid ${tokens.line}` }} />}>
                {data.recentJobApplications.map((job) => (
                  <Stack key={job.id} direction="row" spacing={1.5} sx={{ py: 1.25, alignItems: 'center' }}>
                    <Box sx={{ flex: 1, minWidth: 0 }}>
                      <Typography variant="body2" sx={{ fontWeight: 700 }} noWrap>
                        {job.companyName}
                      </Typography>
                      <Typography variant="caption" color="text.secondary" noWrap component="p">
                        {[job.positionTitle, job.appliedDate && `${formatDate(job.appliedDate)} 지원`]
                          .filter(Boolean)
                          .join(' · ') || ' '}
                      </Typography>
                    </Box>
                    <JobStatusChip status={job.status} />
                  </Stack>
                ))}
              </Stack>
            )}
          </Section>
        </>
      )}
    </Stack>
  )
}
