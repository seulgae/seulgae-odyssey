import { useState } from 'react'
import CalendarMonthOutlined from '@mui/icons-material/CalendarMonthOutlined'
import { Alert, Box, Button, Card, Chip, LinearProgress, MenuItem, Stack, TextField, Typography } from '@mui/material'
import Dialog from '@mui/material/Dialog'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import { Link } from 'react-router-dom'
import { createPlan, fetchPlanner, fetchTodos, linkPlanTodo, unlinkPlanTodo } from '../api/odyssey.js'
import { useAuth } from '../auth/authContext.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import useMemberData from '../hooks/useMemberData.js'
import { todayString } from '../utils/date.js'

const EMPTY_PLANNER = { plans: [], links: [] }
const EMPTY_TODOS = []

/**
 * 월간 목표에 주간 과제를 등록하고 기존 할 일로 달성률을 표시한다.
 * @author seulgae
 * @version 1.0, 월간·주간·할 일 연결 화면 추가
 * @see "TodosPage"
 */
export default function PlannerPage() {
  const { requireLogin, openLogin } = useAuth()
  const planner = useMemberData(fetchPlanner, EMPTY_PLANNER)
  const todos = useMemberData(fetchTodos, EMPTY_TODOS)
  const [draft, setDraft] = useState(null)
  const [linkDraft, setLinkDraft] = useState(null)
  const [promptPlan, setPromptPlan] = useState(null)
  const [report, setReport] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const { plans, links } = planner.data ?? EMPTY_PLANNER
  const available = (todos.data ?? EMPTY_TODOS).filter((todo) => !links.some((link) => link.todoId === todo.id))
  const today = todayString()

  /**
   * 등록 또는 연결 작업을 처리하고 결과를 갱신한다.
   * @param {() => Promise<unknown>} action 플래너 변경 요청
   */
  const save = async (action) => {
    setBusy(true)
    setError('')
    try {
      await action()
      setDraft(null)
      setLinkDraft(null)
      planner.reload()
    } catch (problem) {
      setError(problem.message)
    } finally {
      setBusy(false)
    }
  }

  /**
   * 목표의 하위 주간 과제와 관련 할 일을 찾는다.
   * @param {number} planId 주간 과제 ID
   * @returns {object[]} 연결되어 있는 할 일
   */
  const linkedTodos = (planId) => (todos.data ?? EMPTY_TODOS).filter(
    (todo) => links.some((link) => link.planId === planId && link.todoId === todo.id),
  )

  return (
    <>
      <PageHeader icon={CalendarMonthOutlined} title="플래너" description="월간 목표를 주간 과제와 할 일로 나눠요."
        addLabel="월간 목표 추가" onAdd={() => requireLogin() && setDraft({ parentId: null, title: '', dueDate: today })} />
      <LoadState {...planner} onRetry={planner.reload} />
      <LoadState {...todos} onRetry={todos.reload} />
      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {draft && (
        <Card component="form" sx={{ p: 2, mb: 2 }} onSubmit={(event) => {
          event.preventDefault()
          void save(() => createPlan({ ...draft, title: draft.title.trim() }))
        }}>
          <Stack spacing={1.5}>
            <Typography component="h2" variant="h6">{draft.parentId ? '주간 과제 추가' : '월간 목표 추가'}</Typography>
            <TextField required label="제목" value={draft.title} slotProps={{ htmlInput: { maxLength: 200 } }}
              onChange={(event) => setDraft({ ...draft, title: event.target.value })} />
            <TextField required type="date" label="마감일" value={draft.dueDate}
              slotProps={{ inputLabel: { shrink: true } }} onChange={(event) => setDraft({ ...draft, dueDate: event.target.value })} />
            <Stack direction="row" spacing={1} justifyContent="flex-end">
              <Button disabled={busy} onClick={() => setDraft(null)}>취소</Button>
              <Button type="submit" variant="contained" disabled={busy || !draft.title.trim()}>저장</Button>
            </Stack>
          </Stack>
        </Card>
      )}
      {planner.data && !plans.length && (
        <Card>
          <EmptyState icon={CalendarMonthOutlined} title={planner.isGuest ? '로그인하면 계획을 저장할 수 있어요' : '등록한 월간 목표가 없어요'}
            action={planner.isGuest && <Button onClick={openLogin}>로그인</Button>} />
        </Card>
      )}
      <Stack spacing={2}>
        {plans.filter(({ parentId }) => parentId == null).map((month) => {
          const weeks = plans.filter(({ parentId }) => parentId === month.id)
          const monthTodos = weeks.flatMap(({ id }) => linkedTodos(id))
          const completed = monthTodos.filter((todo) => todo.completed).length
          const percent = monthTodos.length ? Math.round(completed * 100 / monthTodos.length) : 0
          return (
            <Card component="section" key={month.id} sx={{ p: { xs: 1.5, sm: 2.5 } }}>
              <Stack direction="row" useFlexGap sx={{ justifyContent: 'space-between', flexWrap: 'wrap', gap: 1 }}>
                <Box>
                  <Typography variant="caption" color="primary.dark">월간 목표 · {month.dueDate}</Typography>
                  <Typography component="h2" variant="h6" sx={{ overflowWrap: 'anywhere' }}>{month.title}</Typography>
                </Box>
                <Button onClick={() => setDraft({ parentId: month.id, title: '', dueDate: today })}>주간 과제 추가</Button>
              </Stack>
              <Typography variant="body2" sx={{ mt: 1.5, mb: 0.75 }}>할 일 {completed}/{monthTodos.length}개 완료 · {percent}%</Typography>
              <LinearProgress variant="determinate" value={percent} aria-label={`${month.title} 달성률`} />
              <Stack spacing={1.5} sx={{ mt: 2 }}>
                {weeks.map((week) => {
                  const tasks = linkedTodos(week.id)
                  const weekCompleted = tasks.filter((todo) => todo.completed).length
                  const status = tasks.length && weekCompleted === tasks.length ? '완료' : week.dueDate < today ? '미달성' : '진행 중'
                  return (
                    <Box key={week.id} sx={{ bgcolor: '#f0f6f4', p: 1.5, borderRadius: 1 }}>
                      <Stack direction="row" gap={1} alignItems="center" flexWrap="wrap">
                        <Typography component="h3" fontWeight={700} sx={{ overflowWrap: 'anywhere' }}>{week.title}</Typography>
                        <Chip size="small" label={status} color={status === '미달성' ? 'warning' : 'default'} />
                      </Stack>
                      <Typography variant="body2" color="text.secondary">{week.dueDate} 마감 · {weekCompleted}/{tasks.length}개 완료</Typography>
                      <Stack direction="row" useFlexGap sx={{ gap: 0.5, flexWrap: 'wrap' }}>
                        <Button size="small" onClick={() => {
                          setReport('')
                          setPromptPlan(week)
                        }}>개발 브리핑·평가</Button>
                        {status === '미달성' && (
                          <Button size="small" onClick={() => setDraft({ parentId: month.id, title: week.title, dueDate: today })}>
                            재도전
                          </Button>
                        )}
                      </Stack>
                      {tasks.map((todo) => (
                        <Stack key={todo.id} direction="row" gap={1} alignItems="center" justifyContent="space-between">
                          <Button component={Link} to={`/todos?todo=${todo.id}`} sx={{ minWidth: 0, textAlign: 'left', overflowWrap: 'anywhere' }}>
                            {todo.completed ? '완료 · ' : ''}{todo.title}
                          </Button>
                          <Button size="small" disabled={busy} sx={{ flexShrink: 0 }}
                            onClick={() => save(() => unlinkPlanTodo(week.id, todo.id))}>연결 해제</Button>
                        </Stack>
                      ))}
                      {linkDraft?.planId === week.id ? (
                        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1} sx={{ mt: 1 }}>
                          <TextField select label="기존 할 일" value={linkDraft.todoId}
                            onChange={(event) => setLinkDraft({ planId: week.id, todoId: event.target.value })}>
                            {available.map((todo) => <MenuItem key={todo.id} value={todo.id}>{todo.title}</MenuItem>)}
                          </TextField>
                          <Button disabled={busy || !linkDraft.todoId}
                            onClick={() => save(() => linkPlanTodo(week.id, linkDraft.todoId))}>연결</Button>
                          <Button disabled={busy} onClick={() => setLinkDraft(null)}>취소</Button>
                        </Stack>
                      ) : (
                        <Button size="small" disabled={busy || !available.length}
                          onClick={() => setLinkDraft({ planId: week.id, todoId: '' })}>할 일 연결</Button>
                      )}
                    </Box>
                  )
                })}
              </Stack>
            </Card>
          )
        })}
      </Stack>
      {promptPlan && (
        <Dialog open onClose={() => setPromptPlan(null)} aria-labelledby="planner-prompt-title" fullWidth>
          <DialogTitle id="planner-prompt-title">개발 과제 브리핑·평가</DialogTitle>
          <DialogContent>
            <Stack spacing={2} sx={{ pt: 1 }}>
              <TextField label="작업 내역과 검증 근거" value={report} onChange={(event) => setReport(event.target.value)}
                multiline minRows={3} placeholder="구현 내용, 주요 판단, 테스트 결과, PR 링크를 적어 주세요." />
              <TextField label="GPT에 붙여넣을 프롬프트" multiline minRows={7} slotProps={{ input: { readOnly: true } }}
                value={[
                  '슬개기술연구소의 취업 준비용 실무 개발 과제를 검토해 줘.',
                  `과제: ${promptPlan.title}`,
                  `마감일: ${promptPlan.dueDate}`,
                  report.trim()
                    ? `작업 보고:\n${report.trim()}\n기술별로 확인된 근거, 보완할 점, 후속 실습 한 가지를 평가해 줘. 확인할 수 없으면 근거 부족으로 표시해 줘.`
                    : '마감일까지 구현할 수 있는 작업 범위, 예상 소요 시간, 단계별 할 일과 확인 가능한 완료 기준을 브리핑해 줘.',
                ].join('\n')} />
              <Button onClick={() => setPromptPlan(null)} sx={{ alignSelf: 'flex-end' }}>닫기</Button>
            </Stack>
          </DialogContent>
        </Dialog>
      )}
    </>
  )
}
