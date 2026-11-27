import LibraryBooksOutlined from '@mui/icons-material/LibraryBooksOutlined'
import MenuBookOutlined from '@mui/icons-material/MenuBookOutlined'
import SpaceDashboardOutlined from '@mui/icons-material/SpaceDashboardOutlined'
import TaskAltOutlined from '@mui/icons-material/TaskAltOutlined'
import WorkOutlineOutlined from '@mui/icons-material/WorkOutlineOutlined'

/**
 * 메뉴 정의 (데스크톱 사이드바·모바일 하단 탭이 함께 사용)
 * - label: 사이드바 표시명, short: 모바일 하단 탭 표시명
 */
export const navGroups = [
  {
    title: '대시보드',
    items: [{ label: '홈', short: '홈', path: '/', icon: SpaceDashboardOutlined }],
  },
  {
    title: '기록',
    items: [
      { label: '해야 할 일', short: '할 일', path: '/todos', icon: TaskAltOutlined },
      { label: '학습 목록', short: '문제집', path: '/books', icon: LibraryBooksOutlined },
      { label: '학습 진도', short: '학습', path: '/studies', icon: MenuBookOutlined },
      { label: '회사 지원 현황', short: '지원', path: '/jobs', icon: WorkOutlineOutlined },
    ],
  },
]

export const navItems = navGroups.flatMap((group) => group.items)

export function isActivePath(itemPath, pathname) {
  return itemPath === '/' ? pathname === '/' : pathname.startsWith(itemPath)
}
