import CampaignOutlined from '@mui/icons-material/CampaignOutlined'
import CodeRounded from '@mui/icons-material/CodeRounded'
import LibraryBooksOutlined from '@mui/icons-material/LibraryBooksOutlined'
import MenuBookOutlined from '@mui/icons-material/MenuBookOutlined'
import NewspaperOutlined from '@mui/icons-material/NewspaperOutlined'
import SpaceDashboardOutlined from '@mui/icons-material/SpaceDashboardOutlined'
import TaskAltOutlined from '@mui/icons-material/TaskAltOutlined'
import TodayOutlined from '@mui/icons-material/TodayOutlined'
import TimerOutlined from '@mui/icons-material/TimerOutlined'
import WorkOutlineOutlined from '@mui/icons-material/WorkOutlineOutlined'

const home = { label: '홈', short: '홈', path: '/', icon: SpaceDashboardOutlined }
const todayTodos = { label: '오늘 To-do List', short: 'To-do', path: '/today-todos', icon: TodayOutlined, description: '오늘 할 일과 밀린 할 일을 봐요' }
const todos = { label: '일정 플래너', short: '플래너', path: '/todos', icon: TaskAltOutlined }
const assignments = { label: '개발 과제', path: '/dev-assignments', icon: CodeRounded, description: '개발 과제의 범위와 마감일을 정해요' }
const books = {
  label: '학습 목록',
  short: '문제집',
  path: '/books',
  icon: LibraryBooksOutlined,
  description: 'AI로 만든 문제집을 책처럼 풀어요',
}
const studies = { label: '학습 진도', short: '학습', path: '/studies', icon: MenuBookOutlined }
const postings = {
  label: '채용 공고',
  short: '공고',
  path: '/postings',
  icon: CampaignOutlined,
  description: '조건에 맞는 공고를 모아 보고 지원 현황에 담아요',
}
const articles = {
  label: '업계 기사',
  short: '기사',
  path: '/articles',
  icon: NewspaperOutlined,
  description: '시장 기사를 담고 내 생각을 적어 AI와 토론해요',
}
const jobs = { label: '회사 지원 현황', short: '지원', path: '/jobs', icon: WorkOutlineOutlined }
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
  { title: '기록', items: [todayTodos, todos, books, studies, assignments, articles, postings, jobs, pomodoro] },
]

export const navItems = navGroups.flatMap((group) => group.items)

/** 모바일 하단 가운데 오디세이 버튼을 누르면 나오는 기능 목록 */
export const exploreItems = [todos, assignments, books, postings, articles, pomodoro]

export const mobileItems = [home, todayTodos, { center: true, path: '#explore' }, studies, jobs]

export function isActivePath(itemPath, pathname) {
  return itemPath === '/' ? pathname === '/' : pathname.startsWith(itemPath)
}
