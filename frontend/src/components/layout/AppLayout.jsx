import { useState } from 'react'
import MenuRounded from '@mui/icons-material/MenuRounded'
import AppBar from '@mui/material/AppBar'
import Box from '@mui/material/Box'
import IconButton from '@mui/material/IconButton'
import Toolbar from '@mui/material/Toolbar'
import { alpha } from '@mui/material/styles'
import { Link as RouterLink, Outlet, useLocation } from 'react-router-dom'
import { tokens } from '../../app/theme.js'
import Logo from '../common/Logo.jsx'
import MobileNav from './MobileNav.jsx'
import Sidebar from './Sidebar.jsx'
import UserMenu from './UserMenu.jsx'
import { isActivePath, navItems } from './navItems.js'

/**
 * 상단 헤더와 페이지별로 선택된 메뉴를 표시하는 공통 레이아웃.
 * - md 이상(데스크톱): 상단 헤더 + 좌측 사이드바(접기 가능) + 둥근 회색 본문 영역
 * - md 미만(모바일): 상단 헤더 + 본문 + 하단 탭
 * @author seulgae
 * @version 1.0, 현재 페이지 이름을 상단 워드마크에 표시
 * @see Logo
 */
export default function AppLayout() {
  const [sidebarOpen, setSidebarOpen] = useState(true)
  const { pathname } = useLocation()
  const currentPage = navItems.find(({ path }) => isActivePath(path, pathname))
  const logoPage = currentPage?.path === '/' ? 'home' : currentPage?.label

  return (
    <Box sx={{ minHeight: '100%', bgcolor: 'background.paper' }}>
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
          <Box
            component={RouterLink}
            to="/"
            aria-label="홈으로 이동"
            sx={{ textDecoration: 'none', minWidth: { md: tokens.sidebarWidth - 40 }, flexShrink: 0 }}
          >
            <Logo page={logoPage} size={{ xs: 'clamp(14px, 4vw, 18px)', md: 20 }} />
          </Box>
          <IconButton
            onClick={() => setSidebarOpen((open) => !open)}
            aria-label="메뉴 접기/펼치기"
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
          <Box sx={{ ml: 'auto' }}>
            <UserMenu />
          </Box>
        </Toolbar>
      </AppBar>

      {/* 데스크톱 사이드바 */}
      <Box
        sx={{
          display: { xs: 'none', md: 'block' },
          position: 'fixed',
          top: tokens.headerHeight,
          bottom: 0,
          left: 0,
          width: tokens.sidebarWidth,
          transform: sidebarOpen ? 'none' : `translateX(-${tokens.sidebarWidth}px)`,
          transition: 'transform 0.2s ease',
        }}
      >
        <Sidebar />
      </Box>

      <Box
        component="main"
        sx={{
          pt: `${tokens.headerHeight}px`,
          ml: { md: sidebarOpen ? `${tokens.sidebarWidth}px` : 0 },
          mr: { md: 2.5 },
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
