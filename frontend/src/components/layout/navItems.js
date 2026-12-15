import SpaceDashboardOutlined from '@mui/icons-material/SpaceDashboardOutlined'
import TaskAltOutlined from '@mui/icons-material/TaskAltOutlined'
import TodayOutlined from '@mui/icons-material/TodayOutlined'
import TimerOutlined from '@mui/icons-material/TimerOutlined'

const home = { label: '홈', short: '홈', path: '/', icon: SpaceDashboardOutlined }
const todayTodos = { label: '오늘 To-do List', short: 'To-do', path: '/today-todos', icon: TodayOutlined, description: '오늘 할 일과 밀린 할 일을 봐요' }
const todos = { label: '일정 플래너', short: '플래너', path: '/todos', icon: TaskAltOutlined }
const pomodoro = {
  label: '뽀모도로 타이머',
  path: '/pomodoro',
  icon: TimerOutlined,
  description: '집중 시간과 반복 횟수를 정해요',
}

/**
 * 메뉴 정의
 * - navGroups: 데스크톱 사이드바
 * - mobileItems: 모바일 하단 탭 (가운데 center 칸은 오디세이 버튼 → exploreItems 시트)
 * - label: 사이드바 표시명, short: 모바일 하단 탭 표시명
 */
export const navGroups = [
  { title: '대시보드', items: [home] },
  { title: '기록', items: [todayTodos, todos, pomodoro] },
]

export const navItems = navGroups.flatMap((group) => group.items)

/** 모바일 하단 가운데 오디세이 버튼을 누르면 나오는 기능 목록 */
export const exploreItems = [todos, pomodoro]

export const mobileItems = [home, todayTodos, { center: true, path: '#explore' }, todos, pomodoro]

export function isActivePath(itemPath, pathname) {
  return itemPath === '/' ? pathname === '/' : pathname.startsWith(itemPath)
}
