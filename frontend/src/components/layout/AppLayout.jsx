import { useState } from 'react'
import MenuRounded from '@mui/icons-material/MenuRounded'
import AppBar from '@mui/material/AppBar'
import Box from '@mui/material/Box'
import IconButton from '@mui/material/IconButton'
import Toolbar from '@mui/material/Toolbar'
import { alpha } from '@mui/material/styles'
import { Outlet, useLocation } from 'react-router-dom'
import { tokens } from '../../app/theme.js'
import MobileNav from './MobileNav.jsx'
import Sidebar from './Sidebar.jsx'
import UserMenu from './UserMenu.jsx'
import NotificationBell from '../../features/notification/NotificationBell.jsx'
import { useAuth } from '../../auth/authContext.js'
import { packagedAndroid } from '../../offline/storage.js'

/**
 * 상단 헤더와 페이지별로 선택된 메뉴를 표시하는 공통 레이아웃.
 * - md 이상(데스크톱): 상단 헤더 + 우측 사이드바(접기 가능) + 둥근 회색 본문 영역
 * - md 미만(모바일): 상단 헤더 + 본문 + 하단 탭
 * @author seulgae
 * @version 1.0, 프로필은 왼쪽에, 알림과 메뉴 버튼은 오른쪽에 배치
 * @see UserMenu
 */
export default function AppLayout() {
  const [sidebarOpen, setSidebarOpen] = useState(true)
  const { pathname } = useLocation()
  const { offline } = useAuth()

  if (packagedAndroid) {
    return (
      <Box component="main" sx={{ minHeight: '100vh', bgcolor: 'background.default', p: 2 }}>
        {!offline && <Box sx={{ mb: 2 }}><UserMenu /></Box>}
        <Outlet />
      </Box>
    )
  }

  if (/^\/research(?:\/|$)/.test(pathname) && (offline || navigator.userAgent.endsWith(' OdysseyAndroid'))) {
    return (
      <Box component="main" sx={{ minHeight: '100vh', bgcolor: 'background.default', p: 2 }}>
        <Outlet />
      </Box>
    )
  }

  return (
    <Box sx={{ minHeight: '100%', bgcolor: 'background.paper', overflowX: 'clip' }}>
      <AppBar
        data-odyssey-chrome
        position="fixed"
        elevation={0}
        sx={{
          bgcolor: alpha('#ffffff', 0.92),
          backdropFilter: 'blur(8px)',
          color: 'text.primary',
          borderBottom: { xs: `1px solid ${tokens.line}`, md: 'none' },
        }}
      >
        <Toolbar sx={{ height: tokens.headerHeight, gap: 2, px: { xs: 2, md: 3 } }}>
          <Box sx={{ minWidth: 0, mr: 'auto' }}>
            <UserMenu />
          </Box>
          <NotificationBell />
          <IconButton
            onClick={() => setSidebarOpen((open) => !open)}
            aria-label="메뉴 접기/펼치기"
            aria-expanded={sidebarOpen}
            aria-controls="desktop-sidebar"
            sx={{
              display: { xs: 'none', md: 'inline-flex' },
              borderRadius: 2,
              color: 'primary.main',
              bgcolor: alpha(tokens.accent, 0.08),
              '&:hover': { bgcolor: alpha(tokens.accent, 0.16) },
            }}
          >
            <MenuRounded fontSize="small" />
          </IconButton>
        </Toolbar>
      </AppBar>

      {/* 데스크톱 사이드바 */}
      <Box
        id="desktop-sidebar"
        data-odyssey-chrome
        inert={!sidebarOpen}
        sx={{
          display: { xs: 'none', md: 'block' },
          position: 'fixed',
          top: tokens.headerHeight,
          bottom: 0,
          right: 0,
          width: tokens.sidebarWidth,
          transform: sidebarOpen ? 'none' : 'translateX(100%)',
          transition: 'transform 0.2s ease',
        }}
      >
        <Sidebar />
      </Box>

      <Box
        component="main"
        data-odyssey-content
        sx={{
          pt: `${tokens.headerHeight}px`,
          ml: { md: 2.5 },
          mr: { md: sidebarOpen ? `${tokens.sidebarWidth}px` : 2.5 },
          transition: 'margin 0.2s ease',
          minHeight: '100vh',
        }}
      >
        <Box
          sx={{
            bgcolor: { xs: 'background.default', md: tokens.content },
            borderRadius: { md: `${tokens.radiusCard}px ${tokens.radiusCard}px 0 0` },
            minHeight: `calc(100vh - ${tokens.headerHeight}px)`,
            px: { xs: 2, sm: 3 },
            pt: { xs: 2, md: 3 },
            pb: { xs: `calc(${tokens.bottomNavHeight + 24}px + env(safe-area-inset-bottom))`, md: 4 },
          }}
        >
          <Box sx={{ maxWidth: 1200, mx: 'auto' }}>
            <Outlet />
          </Box>
        </Box>
      </Box>

      <MobileNav />
    </Box>
  )
}
