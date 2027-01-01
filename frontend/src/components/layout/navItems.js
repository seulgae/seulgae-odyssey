import SpaceDashboardOutlined from '@mui/icons-material/SpaceDashboardOutlined'
import TaskAltOutlined from '@mui/icons-material/TaskAltOutlined'
import TodayOutlined from '@mui/icons-material/TodayOutlined'
import WorkOutlineOutlined from '@mui/icons-material/WorkOutlineOutlined'
import MenuBookOutlined from '@mui/icons-material/MenuBookOutlined'

const home = { label: '홈', short: '홈', path: '/', icon: SpaceDashboardOutlined }
const todayTodos = { label: '오늘 To-do List', short: 'To-do', path: '/today-todos', icon: TodayOutlined, description: '오늘 할 일과 밀린 할 일을 봐요' }
const todos = { label: '일정 플래너', short: '플래너', path: '/todos', icon: TaskAltOutlined }
const jobs = { label: '회사 지원 현황', path: '/jobs', icon: WorkOutlineOutlined, description: '관심 공고와 지원 단계를 관리해요' }
export const researchEnabled = import.meta.env.VITE_RESEARCH_ENABLED === 'true'
const researchItems = researchEnabled
  ? [{ label: '취업 준비', path: '/research', icon: MenuBookOutlined, description: '면접 복기와 기술 공부 글을 읽어요' }]
  : []

/**
 * 메뉴 정의
 * - navGroups: 데스크톱 사이드바
 * - mobileItems: 모바일 하단 탭 (가운데 center 칸은 오디세이 버튼 → exploreItems 시트)
 * - label: 사이드바 표시명, short: 모바일 하단 탭 표시명
 */
export const navGroups = [
  { title: '대시보드', items: [home] },
  { title: '기록', items: [todayTodos, todos, jobs, ...researchItems] },
]

export const navItems = navGroups.flatMap((group) => group.items)

/** 모바일 하단 가운데 오디세이 버튼을 누르면 나오는 기능 목록 */
export const exploreItems = [todos, jobs, ...researchItems]

export const mobileItems = [home, todayTodos, { center: true, path: '#explore' }, todos]

export function isActivePath(itemPath, pathname) {
  return itemPath === '/' ? pathname === '/' : pathname.startsWith(itemPath)
}
