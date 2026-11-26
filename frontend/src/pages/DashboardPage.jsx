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
import { fetchDashboard, setTodoCompleted } from '../api/odyssey.js'
import { tokens } from '../app/theme.js'
import { useAuth } from '../auth/authContext.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import SummaryCard from '../components/common/SummaryCard.jsx'
import { ACTIVE_JOB_STATUSES, JOB_STATUS, JOB_STATUS_KEYS } from '../features/job/jobMeta.js'
import JobStatusChip from '../features/job/JobStatusChip.jsx'
import TodoItem from '../features/todo/TodoItem.jsx'
import useApiData from '../hooks/useApiData.js'
import { formatDate, formatToday } from '../utils/date.js'

function Section({ title, to, children }) {
  return (
    <Card sx={{ p: { xs: 2, md: 2.5 }, height: '100%' }}>
      <Stack direction="row" sx={{ alignItems: 'center', mb: 1 }}>
        <Typography variant="h6" sx={{ fontSize: 17 }}>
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

export default function DashboardPage() {
  const { member } = useAuth()
  const { data, error, loading, reload } = useApiData(fetchDashboard)

  const toggleTodo = async (todo, completed) => {
    await setTodoCompleted(todo.id, completed)
    reload()
  }

  const jobCounts = data?.jobStatusCounts ?? {}
  const activeJobs = ACTIVE_JOB_STATUSES.reduce((sum, key) => sum + (jobCounts[key] ?? 0), 0)
  const totalJobs = JOB_STATUS_KEYS.reduce((sum, key) => sum + (jobCounts[key] ?? 0), 0)

  return (
    <Stack spacing={{ xs: 2.5, md: 3 }}>
      <Box>
        <Typography variant="body2" color="text.secondary">
          {formatToday()}
        </Typography>
        <Typography variant="h5" component="h1" sx={{ mt: 0.25 }}>
          {member?.nickname}님, 오늘도 한 걸음씩
        </Typography>
      </Box>

      <LoadState loading={loading} error={error} data={data} onRetry={reload} />

      {data && (
        <>
          {/* 요약 카드: 모바일은 옆으로 넘기기, 데스크톱은 3열 */}
          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: { xs: 'repeat(3, 72%)', sm: 'repeat(3, 1fr)' },
              gap: { xs: 1.5, md: 2.5 },
              overflowX: { xs: 'auto', sm: 'visible' },
              scrollSnapType: 'x mandatory',
              mx: { xs: -2, sm: 0 },
              px: { xs: 2, sm: 0 },
              pb: { xs: 0.5, sm: 0 },
              '& > *': { scrollSnapAlign: 'start' },
              scrollbarWidth: 'none',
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
                <EmptyState compact icon={TaskAltOutlined} title="남은 할 일이 없어요" />
              ) : (
                data.upcomingTodos.map((todo) => <TodoItem key={todo.id} todo={todo} onToggle={toggleTodo} />)
              )}
            </Section>

            <Section title="진행 중인 학습" to="/studies">
              {data.activeStudies.length === 0 ? (
                <EmptyState compact icon={MenuBookOutlined} title="진행 중인 학습이 없어요" />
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
              <EmptyState compact icon={WorkOutlineOutlined} title="아직 기록한 지원 내역이 없어요" />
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
