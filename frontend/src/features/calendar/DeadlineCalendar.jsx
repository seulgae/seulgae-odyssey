import { useState } from 'react'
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
import { formatDate, todayString } from '../../utils/date.js'
import { tokens } from '../../app/theme.js'

const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토']
const TODO_TONE = { bgcolor: tokens.accentSoft, color: tokens.accentInk }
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
 * 할 일을 마감일별로 요약하는 월간 달력.
 * 모바일에서는 건수를 보여주고 선택한 날짜의 목록은 달력 아래에 펼친다.
 * @author seulgae
 * @version 1.2, 할 일만 표시 (채용 공고·개발 과제 제거)
 * @see DashboardPage
 */
export default function DeadlineCalendar({ todos, todosError, onRetryTodos }) {
  const today = todayString()
  const [month, setMonth] = useState(today.slice(0, 7))
  const [selectedDay, setSelectedDay] = useState(today)
  const [year, monthNumber] = month.split('-').map(Number)
  const monthStart = new Date(year, monthNumber - 1, 1)
  const dayCount = new Date(year, monthNumber, 0).getDate()
  const todosByDate = groupByDate(todos, 'dueDate')
  const selectedTodos = selectedDay ? todosByDate.get(selectedDay) ?? [] : []
  // 할 일은 맨 위 하나만 보이고 "외 n건" 으로 접는다
  const [expandedDay, setExpandedDay] = useState(null)
  const todosExpanded = expandedDay === selectedDay
  const visibleTodos = todosExpanded ? selectedTodos : selectedTodos.slice(0, 1)
  const hiddenCount = selectedTodos.length - visibleTodos.length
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
      <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(7, minmax(0, 1fr))', gap: { xs: 0.25, sm: 0.5 } }}>
        {WEEKDAYS.map((day) => (
          <Typography key={day} variant="caption" color="text.secondary" sx={{ textAlign: 'center', py: 0.5 }}>{day}</Typography>
        ))}
        {weeks.flat().map((date, index) => {
          if (!date) return <Box key={`blank-${index}`} />
          const day = Number(date.slice(-2))
          const dayTodos = todosByDate.get(date) ?? []
          return (
            <ButtonBase
              key={date}
              onClick={() => setSelectedDay(date)}
              aria-label={`${formatDate(date)}, 할 일 ${dayTodos.length}건`}
              aria-current={date === today ? 'date' : undefined}
              aria-pressed={date === selectedDay}
              sx={{
                flexDirection: 'column', alignItems: 'stretch', justifyContent: 'flex-start',
                minWidth: 0, minHeight: { xs: 56, sm: 94 },
                border: 1, borderRadius: 1, borderColor: date === selectedDay ? 'primary.main' : 'divider',
                bgcolor: date === selectedDay ? tokens.accentSoft : 'background.paper',
                px: { xs: 0.5, sm: 0.75 }, py: { xs: 0.5, sm: 0.75 }, textAlign: 'left',
              }}
            >
              <Typography component="span" variant="caption" sx={{ px: 0.25, fontWeight: 700 }}>{day}</Typography>
              {dayTodos.length > 0 && (
                <Typography component="span" variant="caption" noWrap sx={{ ...TODO_TONE, mt: 0.25, px: 0.5, borderRadius: 0.75, lineHeight: 1.35 }}>
                  {/* 제목만 말줄임하고 "외 n건" 은 항상 보이게 */}
                  <Box component="span" sx={{ display: { xs: 'none', sm: 'flex' }, minWidth: 0 }}>
                    <Box component="span" sx={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{dayTodos[0].title}</Box>
                    {dayTodos.length > 1 && <Box component="span" sx={{ flexShrink: 0, whiteSpace: 'nowrap' }}>&nbsp;외 {dayTodos.length - 1}건</Box>}
                  </Box>
                  <Box component="span" sx={{ display: { xs: 'inline', sm: 'none' } }}>{dayTodos.length}</Box>
                </Typography>
              )}
            </ButtonBase>
          )
        })}
      </Box>
      {selectedDay && (
        <Stack spacing={1} sx={{ mt: 2, pt: 1.5, borderTop: 1, borderColor: 'divider' }}>
          <Typography sx={{ fontWeight: 700 }} component="h3">{formatDate(selectedDay)}</Typography>
          {selectedTodos.length === 0 && (
            <Typography variant="body2" color="text.secondary">예정된 마감이 없어요.</Typography>
          )}
          {visibleTodos.map((todo) => (
            <Button key={todo.id} component={RouterLink} to={`/todos?todo=${todo.id}`}
              sx={{ ...TODO_TONE, justifyContent: 'flex-start', textAlign: 'left', overflowWrap: 'anywhere' }}>
              {todo.title}{todo.completed && ' (완료)'}
            </Button>
          ))}
          {hiddenCount > 0 && (
            <Button size="small" onClick={() => setExpandedDay(selectedDay)} sx={{ alignSelf: 'flex-start' }}>
              할 일 외 {hiddenCount}건 더 보기
            </Button>
          )}
          {todosExpanded && selectedTodos.length > 1 && (
            <Button size="small" onClick={() => setExpandedDay(null)} sx={{ alignSelf: 'flex-start' }}>
              할 일 접기
            </Button>
          )}
        </Stack>
      )}
    </Card>
  )
}
