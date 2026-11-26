import { useState } from 'react'
import ContentPasteGoRounded from '@mui/icons-material/ContentPasteGoRounded'
import MenuRounded from '@mui/icons-material/MenuRounded'
import AppBar from '@mui/material/AppBar'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import IconButton from '@mui/material/IconButton'
import Stack from '@mui/material/Stack'
import Toolbar from '@mui/material/Toolbar'
import { alpha } from '@mui/material/styles'
import { Link as RouterLink, Outlet } from 'react-router-dom'
import { tokens } from '../../app/theme.js'
import ImportDialog from '../../features/import/ImportDialog.jsx'
import Logo from '../common/Logo.jsx'
import MobileNav from './MobileNav.jsx'
import Sidebar from './Sidebar.jsx'
import UserMenu from './UserMenu.jsx'

/**
 * 로그인 후 레이아웃
 * - md 이상(데스크톱): 상단 헤더 + 좌측 사이드바(접기 가능) + 둥근 회색 본문 영역
 * - md 미만(모바일): 상단 헤더 + 본문 + 하단 탭
 */
export default function AppLayout() {
  const [sidebarOpen, setSidebarOpen] = useState(true)
  const [importOpen, setImportOpen] = useState(false)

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
            sx={{ textDecoration: 'none', width: { md: tokens.sidebarWidth - 40 }, flexShrink: 0 }}
          >
            <Logo size={20} />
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
          <Stack direction="row" spacing={1} sx={{ ml: 'auto', alignItems: 'center' }}>
            {/* ChatGPT 답변 붙여넣기: 어느 화면에서든 바로 열 수 있게 헤더에 둔다 */}
            <Button
              variant="contained"
              size="small"
              startIcon={<ContentPasteGoRounded />}
              onClick={() => setImportOpen(true)}
              sx={{ display: { xs: 'none', sm: 'inline-flex' } }}
            >
              ChatGPT 붙여넣기
            </Button>
            <IconButton
              onClick={() => setImportOpen(true)}
              aria-label="ChatGPT 붙여넣기"
              sx={{ display: { xs: 'inline-flex', sm: 'none' }, color: 'primary.main', bgcolor: alpha(tokens.accent, 0.08) }}
            >
              <ContentPasteGoRounded fontSize="small" />
            </IconButton>
            <UserMenu />
          </Stack>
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

      {importOpen && <ImportDialog onClose={() => setImportOpen(false)} />}
    </Box>
  )
}
