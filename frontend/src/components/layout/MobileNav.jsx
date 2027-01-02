import { useRef, useState } from 'react'
import BottomNavigation from '@mui/material/BottomNavigation'
import BottomNavigationAction from '@mui/material/BottomNavigationAction'
import Box from '@mui/material/Box'
import Paper from '@mui/material/Paper'
import { useLocation, useNavigate } from 'react-router-dom'
import { tokens } from '../../app/theme.js'
import ExploreSheet from './ExploreSheet.jsx'
import { exploreItems, isActivePath, mobileItems } from './navItems.js'

/**
 * 모바일 하단 탭. 가운데 오디세이 버튼을 누르면 탐색 메뉴가 열린다.
 * @author seulgae
 * @version 1.3, 탐색 메뉴를 열고 닫을 때 중앙 버튼의 키보드 포커스 관리
 * @see ExploreSheet
 */
export default function MobileNav() {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const [exploreOpen, setExploreOpen] = useState(false)
  const exploreButtonRef = useRef(null)
  const exploring = exploreItems.some((item) => isActivePath(item.path, pathname))
  const current = exploring
    ? '#explore'
    : (mobileItems.find((item) => !item.center && isActivePath(item.path, pathname))?.path ?? false)

  /**
   * 탭으로 이동하거나 중앙 버튼에서 탐색 메뉴를 연다.
   * @param {React.SyntheticEvent} event 하단 탭 선택 이벤트
   * @param {string} path 선택한 탭 경로
   */
  const selectTab = (event, path) => {
    if (path === '#explore') {
      // 메뉴가 배경을 숨기기 전에 열기 버튼에서 포커스를 해제한다.
      event.currentTarget.blur()
      setExploreOpen(true)
    } else {
      navigate(path)
    }
  }

  /** 메뉴가 닫힌 뒤 다른 곳으로 포커스가 이동하지 않았으면 중앙 버튼으로 돌려보낸다. */
  const restoreExploreFocus = () => {
    // 닫힘 전환 뒤 메뉴가 DOM에서 제거된 다음 포커스를 복원한다.
    requestAnimationFrame(() => {
      const button = exploreButtonRef.current
      if (button?.getAttribute('aria-expanded') === 'false' && document.activeElement === document.body) {
        button.focus({ preventScroll: true })
      }
    })
  }

  return (
    <>
      <Paper
        data-odyssey-chrome
        elevation={0}
        sx={{
          position: 'fixed',
          left: 0,
          right: 0,
          bottom: 0,
          zIndex: (theme) => theme.zIndex.appBar,
          display: { xs: 'block', md: 'none' },
          borderTop: `1px solid ${tokens.line}`,
          borderRadius: 0,
          overflow: 'visible',
          pb: 'env(safe-area-inset-bottom)',
        }}
      >
        <BottomNavigation
          showLabels
          value={current}
          onChange={selectTab}
          sx={{
            height: tokens.bottomNavHeight,
            overflow: 'visible',
            '& .MuiBottomNavigationAction-root': { color: 'text.secondary', minWidth: 0, px: 0.5 },
            '& .MuiBottomNavigationAction-label': { whiteSpace: 'nowrap' },
            '& .Mui-selected': { color: 'primary.main' },
            '& .MuiBottomNavigationAction-label.Mui-selected': { fontSize: '0.75rem', fontWeight: 700 },
          }}
        >
          {mobileItems.map((item) =>
            item.center ? (
              <BottomNavigationAction
                key={item.path}
                ref={exploreButtonRef}
                value={item.path}
                aria-label="오디세이 탐색"
                aria-haspopup="dialog"
                aria-expanded={exploreOpen}
                sx={{ overflow: 'visible' }}
                icon={
                  <Box
                    component="span"
                    sx={{
                      display: 'block',
                      width: 56,
                      height: 56,
                      mt: -2.5,
                      borderRadius: '50%',
                      overflow: 'hidden',
                      bgcolor: tokens.surface,
                      border: 3,
                      borderColor: exploring ? 'primary.main' : tokens.surface,
                      boxShadow: '0 6px 16px rgba(15, 23, 42, 0.22)',
                    }}
                  >
                    <Box component="img" src="/icons/icon.svg" alt="" sx={{ width: '100%', height: '100%' }} />
                  </Box>
                }
              />
            ) : (
              <BottomNavigationAction key={item.path} label={item.short} value={item.path} icon={<item.icon />} />
            ),
          )}
        </BottomNavigation>
      </Paper>
      <ExploreSheet open={exploreOpen} onClose={() => setExploreOpen(false)} onExited={restoreExploreFocus} />
    </>
  )
}
