/** 날짜 표시 도우미. 서버와 주고받는 날짜는 'YYYY-MM-DD' 문자열이다. */

export function todayString(timeZone) {
  const now = new Date()
  if (timeZone) return now.toLocaleDateString('sv-SE', { timeZone, year: 'numeric', month: '2-digit', day: '2-digit' })
  const offset = now.getTimezoneOffset() * 60000
  return new Date(now.getTime() - offset).toISOString().slice(0, 10)
}

function toDate(value) {
  const [y, m, d] = value.split('-').map(Number)
  return new Date(y, m - 1, d)
}

/** 오늘 기준 남은 일수 (지났으면 음수) */
export function daysFromToday(value, today = todayString()) {
  if (!value) return null
  return Math.round((toDate(value) - toDate(today)) / 86400000)
}

/** 'D-3', 'D-day', 'D+2' 와 색상 */
export function dDay(value, today) {
  const diff = daysFromToday(value, today)
  if (diff === null) return null
  if (diff === 0) return { label: 'D-day', color: 'warning' }
  if (diff > 0) return { label: `D-${diff}`, color: diff <= 3 ? 'warning' : 'default' }
  return { label: `D+${-diff}`, color: 'error' }
}

/** '11월 26일 (목)' */
export function formatDate(value) {
  if (!value) return ''
  return toDate(value).toLocaleDateString('ko-KR', { month: 'long', day: 'numeric', weekday: 'short' })
}

/** 서버 시각(ISO)을 이 기기 시간대의 'YYYY-MM-DD' 로 */
export function localDateOf(isoDateTime) {
  if (!isoDateTime) return null
  const date = new Date(isoDateTime)
  const offset = date.getTimezoneOffset() * 60000
  return new Date(date.getTime() - offset).toISOString().slice(0, 10)
}

/** 완료 시각 표시: '오늘 14:05', '어제 09:30', '11월 26일 (목) 14:05' */
export function formatDoneAt(isoDateTime) {
  if (!isoDateTime) return ''
  const day = localDateOf(isoDateTime)
  const time = new Date(isoDateTime).toLocaleTimeString('ko-KR', { hour: '2-digit', minute: '2-digit', hour12: false })
  const diff = daysFromToday(day)
  if (diff === 0) return `오늘 ${time}`
  if (diff === -1) return `어제 ${time}`
  return `${formatDate(day)} ${time}`
}
