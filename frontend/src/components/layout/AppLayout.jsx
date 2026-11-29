import { useState } from 'react'
import MenuRounded from '@mui/icons-material/MenuRounded'
import NotificationsNoneRounded from '@mui/icons-material/NotificationsNoneRounded'
import AppBar from '@mui/material/AppBar'
import Box from '@mui/material/Box'
import IconButton from '@mui/material/IconButton'
import Toolbar from '@mui/material/Toolbar'
import { alpha } from '@mui/material/styles'
import { Outlet } from 'react-router-dom'
import { tokens } from '../../app/theme.js'
import MobileNav from './MobileNav.jsx'
import Sidebar from './Sidebar.jsx'
import UserMenu from './UserMenu.jsx'

/**
 * 상단 헤더와 페이지별로 선택된 메뉴를 표시하는 공통 레이아웃.
 * - md 이상(데스크톱): 상단 헤더 + 우측 사이드바(접기 가능) + 둥근 회색 본문 영역
 * - md 미만(모바일): 상단 헤더 + 본문 + 하단 탭
 * @author seulgae
 * @version 1.0, 오른쪽 사이드 메뉴와 상단 알림 버튼 배치
 * @see UserMenu
 */
export default function AppLayout() {
  const [sidebarOpen, setSidebarOpen] = useState(true)

  return (
    <Box sx={{ minHeight: '100%', bgcolor: 'background.paper', overflowX: 'clip' }}>
      <AppBar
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
          <IconButton aria-label="알림 (준비 중)" disabled sx={{ mr: 'auto' }}>
            <NotificationsNoneRounded />
          </IconButton>
          <Box sx={{ minWidth: 0 }}>
            <UserMenu />
          </Box>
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
