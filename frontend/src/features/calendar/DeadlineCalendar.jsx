import { useCallback, useState } from 'react'
import ChevronLeftRounded from '@mui/icons-material/ChevronLeftRounded'
import ChevronRightRounded from '@mui/icons-material/ChevronRightRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import ButtonBase from '@mui/material/ButtonBase'
import Card from '@mui/material/Card'
import IconButton from '@mui/material/IconButton'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { Link as RouterLink } from 'react-router-dom'
import { fetchPostingDeadlines } from '../../api/odyssey.js'
import useMemberData from '../../hooks/useMemberData.js'
import { formatDate, todayString } from '../../utils/date.js'
import { tokens } from '../../app/theme.js'

const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토']
const EMPTY_POSTINGS = []
const TODO_TONE = { bgcolor: tokens.accentSoft, color: tokens.accentInk }
const POSTING_TONE = { bgcolor: '#e3f1f1', color: '#1f5f63' }
const DEVELOPMENT_TONE = { bgcolor: '#e9e3fa', color: '#4b357a' }

/**
 * 마감일이 있는 항목을 날짜별로 묶는다.
 * @param {object[]} items 달력에 표시할 항목
 * @param {string} dateField 날짜를 담은 필드 이름
 * @returns {Map<string, object[]>} 날짜별 항목
 */
function groupByDate(items, dateField) {
  const grouped = new Map()
  for (const item of items) {
    const date = item[dateField]
    if (!date) continue
    if (!grouped.has(date)) grouped.set(date, [])
    grouped.get(date).push(item)
  }
  return grouped
}

/**
 * 할 일과 공용 채용 공고를 마감일별로 요약하는 월간 달력.
 * 모바일에서는 건수를 보여주고 선택한 날짜의 목록은 달력 아래에 펼친다.
 * @author seulgae
 * @version 1.1, 날짜 칸의 "외 n건" 이 잘리지 않게, 날짜 목록의 할 일은 첫 항목 외 n건으로 접기
 * @see DashboardPage
 */
export default function DeadlineCalendar({ todos, todosError, onRetryTodos }) {
  const today = todayString()
  const [month, setMonth] = useState(today.slice(0, 7))
  const [selectedDay, setSelectedDay] = useState(today)
  const [year, monthNumber] = month.split('-').map(Number)
  const monthStart = new Date(year, monthNumber - 1, 1)
  const dayCount = new Date(year, monthNumber, 0).getDate()
  const load = useCallback(() => fetchPostingDeadlines(`${month}-01`), [month])
  const { data: postings, error, reload, isGuest } = useMemberData(load, EMPTY_POSTINGS)
  const ranges = todos.filter(({ startDate, dueDate }) => startDate && dueDate && startDate < dueDate)
  const todosByDate = groupByDate(todos.filter(({ startDate, dueDate }) => !startDate || startDate >= dueDate), 'dueDate')
  const postingsByDate = groupByDate(isGuest ? EMPTY_POSTINGS : postings ?? EMPTY_POSTINGS, 'deadlineDate')
  const selectedTodos = selectedDay ? todos.filter(({ startDate, dueDate }) =>
    dueDate === selectedDay || (startDate && startDate <= selectedDay && selectedDay <= dueDate)) : []
  const selectedPostings = postingsByDate.get(selectedDay) ?? []
  // 할 일은 맨 위 하나만 보이고 "외 n건" 으로 접는다 (개발 과제는 그대로 모두 표시)
  const [expandedDay, setExpandedDay] = useState(null)
  const todosExpanded = expandedDay === selectedDay
  const regularTodos = selectedTodos.filter(({ developmentAssignment }) => !developmentAssignment)
  const visibleTodos = todosExpanded
    ? selectedTodos
    : selectedTodos.filter((todo) => todo.developmentAssignment || todo === regularTodos[0])
  const hiddenCount = todosExpanded ? 0 : regularTodos.length - (regularTodos.length > 0 ? 1 : 0)
  const daySlots = [
    ...Array(monthStart.getDay()).fill(null),
    ...Array.from({ length: dayCount }, (_, index) => `${month}-${String(index + 1).padStart(2, '0')}`),
  ]
  const weeks = Array.from({ length: Math.ceil(daySlots.length / 7) }, (_, index) => daySlots.slice(index * 7, index * 7 + 7))

  /**
   * 표시할 달을 이동하고 이전 달의 선택을 해제한다.
   * @param {number} offset 이동할 개월 수
   */
  const moveMonth = (offset) => {
    const next = new Date(year, monthNumber - 1 + offset, 1)
    setMonth(`${next.getFullYear()}-${String(next.getMonth() + 1).padStart(2, '0')}`)
    setSelectedDay(null)
  }

  return (
    <Card component="section" aria-label="마감 달력" sx={{ p: { xs: 1.25, sm: 2.5 } }}>
      <Stack direction="row" sx={{ alignItems: 'center', justifyContent: 'space-between', mb: 1 }}>
        <IconButton aria-label="이전 달" onClick={() => moveMonth(-1)}><ChevronLeftRounded /></IconButton>
        <Typography component="h2" variant="h6">{year}년 {monthNumber}월 마감 달력</Typography>
        <IconButton aria-label="다음 달" onClick={() => moveMonth(1)}><ChevronRightRounded /></IconButton>
      </Stack>
      {todosError && (
        <Alert severity="warning" sx={{ mb: 1.5 }} action={<Button color="inherit" onClick={onRetryTodos}>다시 시도</Button>}>
          할 일을 불러오지 못했어요.
        </Alert>
      )}
      <Stack direction="row" gap={1} sx={{ px: 0.5, mb: 1.5, flexWrap: 'wrap' }}>
        <Typography variant="caption" sx={{ ...TODO_TONE, px: 1, borderRadius: 1 }}>할 일 마감</Typography>
        <Typography variant="caption" sx={{ ...POSTING_TONE, px: 1, borderRadius: 1 }}>채용 공고 마감</Typography>
        <Typography variant="caption" sx={{ ...DEVELOPMENT_TONE, px: 1, borderRadius: 1 }}>개발 과제 기간</Typography>
      </Stack>
      {error && (
        <Alert severity="warning" sx={{ mb: 1.5 }} action={<Button color="inherit" onClick={reload}>다시 시도</Button>}>
          채용 공고를 불러오지 못했어요.
        </Alert>
      )}
      <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(7, minmax(0, 1fr))', gap: { xs: 0.25, sm: 0.5 } }}>
        {WEEKDAYS.map((day) => (
          <Typography key={day} variant="caption" color="text.secondary" sx={{ textAlign: 'center', py: 0.5 }}>{day}</Typography>
        ))}
        {weeks.map((week, weekIndex) => {
          const segments = ranges.flatMap((todo) => {
            const first = week.findIndex((date) => date && todo.startDate <= date && date <= todo.dueDate)
            if (first === -1) return []
            const last = week.findLastIndex((date) => date && todo.startDate <= date && date <= todo.dueDate)
            return [{ todo, first, last }]
          })
          return (
            <Box key={weekIndex} sx={{
              gridColumn: '1 / -1', display: 'grid', gridTemplateColumns: 'repeat(7, minmax(0, 1fr))',
              columnGap: 'inherit', rowGap: '2px',
            }}>
            {week.map((date, index) => {
              if (!date) return null
              const column = index + 1
              return (
                <Box key={`border-${date}`} aria-hidden="true" sx={{
                  gridColumn: column, gridRow: `1 / span ${segments.length + 1}`, pointerEvents: 'none',
                  border: 1, borderRadius: 1, borderColor: date === selectedDay ? 'primary.main' : 'divider',
                  bgcolor: date === selectedDay ? tokens.accentSoft : 'background.paper',
                }} />
              )
            })}
            {week.map((date, index) => {
              if (!date) return null
              const day = Number(date.slice(-2))
              const dayTodos = todosByDate.get(date) ?? []
              const dayPostings = postingsByDate.get(date) ?? []
              const runningCount = segments.filter(({ first, last }) => index >= first && index <= last).length
              return (
                <ButtonBase
                  key={date}
                  onClick={() => setSelectedDay(date)}
                  aria-label={`${formatDate(date)}, 할 일 ${dayTodos.length}건, 채용 공고 ${dayPostings.length}건, 기간 과제 ${runningCount}건`}
                  aria-current={date === today ? 'date' : undefined}
                  aria-pressed={date === selectedDay}
                  sx={{
                    flexDirection: 'column', alignItems: 'stretch', justifyContent: 'flex-start',
                    gridColumn: index + 1, gridRow: 1, zIndex: 1,
                    minWidth: 0, minHeight: segments.length ? 0 : { xs: 56, sm: 94 },
                    borderRadius: 1, px: { xs: 0.5, sm: 0.75 }, pt: { xs: 0.5, sm: 0.75 },
                    pb: segments.length ? 0 : { xs: 0.5, sm: 0.75 }, textAlign: 'left',
                  }}
                >
                  <Typography component="span" variant="caption" sx={{ px: 0.25, fontWeight: 700 }}>{day}</Typography>
                  {[
                    { key: 'todo', items: dayTodos, first: dayTodos[0]?.title, tone: TODO_TONE },
                    { key: 'posting', items: dayPostings, first: dayPostings[0]?.companyName, tone: POSTING_TONE },
                  ].filter(({ items }) => items.length > 0).map(({ key, items, first, tone }) => (
                    <Typography key={key} component="span" variant="caption" noWrap sx={{ ...tone, mt: 0.25, px: 0.5, borderRadius: 0.75, lineHeight: 1.35 }}>
                      {/* 제목만 말줄임하고 "외 n건" 은 항상 보이게 */}
                      <Box component="span" sx={{ display: { xs: 'none', sm: 'flex' }, minWidth: 0 }}>
                        <Box component="span" sx={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{first}</Box>
                        {items.length > 1 && <Box component="span" sx={{ flexShrink: 0, whiteSpace: 'nowrap' }}>&nbsp;외 {items.length - 1}건</Box>}
                      </Box>
                      <Box component="span" sx={{ display: { xs: 'inline', sm: 'none' } }}>{items.length}</Box>
                    </Typography>
                  ))}
                </ButtonBase>
              )
            })}
            {segments.map(({ todo, first, last }, row) => (
              <ButtonBase key={todo.id} component={RouterLink} to={`/dev-assignments/${todo.id}`}
                aria-label={`${todo.title}, ${todo.startDate}부터 ${todo.dueDate}까지`}
                sx={{
                  ...DEVELOPMENT_TONE, gridColumn: `${first + 1} / ${last + 2}`, gridRow: row + 2, zIndex: 1,
                  mx: { xs: 0.5, sm: 0.75 }, mb: row === segments.length - 1 ? 0.5 : 0,
                  borderRadius: 0.5, px: 0.75, minWidth: 0, minHeight: 24, justifyContent: 'flex-start',
                  opacity: todo.completed ? 0.65 : 1,
                }}>
                <Typography component="span" variant="caption" noWrap>{todo.title}</Typography>
              </ButtonBase>
            ))}
            </Box>
          )
        })}
      </Box>
      {selectedDay && (
        <Stack spacing={1} sx={{ mt: 2, pt: 1.5, borderTop: 1, borderColor: 'divider' }}>
          <Typography sx={{ fontWeight: 700 }} component="h3">{formatDate(selectedDay)}</Typography>
          {selectedTodos.length === 0 && selectedPostings.length === 0 && (
            <Typography variant="body2" color="text.secondary">예정된 마감이 없어요.</Typography>
          )}
          {visibleTodos.map((todo) => (
            <Button key={todo.id} component={RouterLink}
              to={todo.developmentAssignment ? `/dev-assignments/${todo.id}` : `/todos?todo=${todo.id}`}
              sx={{ ...(todo.developmentAssignment ? DEVELOPMENT_TONE : TODO_TONE),
                justifyContent: 'flex-start', textAlign: 'left', overflowWrap: 'anywhere' }}>
              {todo.title}{todo.completed && ' (완료)'}
            </Button>
          ))}
          {hiddenCount > 0 && (
            <Button size="small" onClick={() => setExpandedDay(selectedDay)} sx={{ alignSelf: 'flex-start' }}>
              할 일 외 {hiddenCount}건 더 보기
            </Button>
          )}
          {todosExpanded && regularTodos.length > 1 && (
            <Button size="small" onClick={() => setExpandedDay(null)} sx={{ alignSelf: 'flex-start' }}>
              할 일 접기
            </Button>
          )}
          {selectedPostings.map((posting) => (
            <Button
              key={posting.id}
              component={RouterLink}
              to={`/postings?${new URLSearchParams({ q: posting.companyName, includeClosed: 'true' })}`}
              sx={{ ...POSTING_TONE, justifyContent: 'flex-start', textAlign: 'left', overflowWrap: 'anywhere' }}
            >
              {posting.companyName} · {posting.positionTitle}
            </Button>
          ))}
        </Stack>
      )}
    </Card>
  )
}
