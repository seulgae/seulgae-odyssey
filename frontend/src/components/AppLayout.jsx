import AppBar from '@mui/material/AppBar'
import BottomNavigation from '@mui/material/BottomNavigation'
import BottomNavigationAction from '@mui/material/BottomNavigationAction'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Container from '@mui/material/Container'
import Paper from '@mui/material/Paper'
import Toolbar from '@mui/material/Toolbar'
import Typography from '@mui/material/Typography'
import { Link as RouterLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import navItems from './navItems.js'

const BOTTOM_NAV_HEIGHT = 56

/**
 * Mobile First 레이아웃
 * - xs ~ sm(< 900px): 상단 Header + 하단 Navigation
 * - md 이상: 상단 Header 안에 메뉴 표시, 하단 Navigation 숨김
 */
export default function AppLayout() {
  const location = useLocation()
  const navigate = useNavigate()

  return (
    <Box sx={{ minHeight: '100%', display: 'flex', flexDirection: 'column' }}>
      <AppBar position="sticky" elevation={0}>
        <Toolbar sx={{ gap: 2 }}>
          <Typography
            component={RouterLink}
            to="/"
            variant="h6"
            sx={{ color: 'inherit', textDecoration: 'none', fontWeight: 700, letterSpacing: 1 }}
          >
            SEULGAE ODYSSEY
          </Typography>
          <Box component="nav" sx={{ ml: 'auto', display: { xs: 'none', md: 'flex' }, gap: 0.5 }}>
            {navItems.map((item) => (
              <Button
                key={item.path}
                color="inherit"
                component={RouterLink}
                to={item.path}
                disabled={!item.ready}
                sx={{
                  opacity: item.ready ? 1 : 0.5,
                  fontWeight: location.pathname === item.path ? 700 : 400,
                  '&.Mui-disabled': { color: 'inherit' },
                }}
              >
                {item.label}
              </Button>
            ))}
          </Box>
        </Toolbar>
      </AppBar>

      <Container
        component="main"
        maxWidth="md"
        sx={{
          flex: 1,
          py: 3,
          // 모바일에서 하단 Navigation 높이만큼 여백 확보
          pb: { xs: `${BOTTOM_NAV_HEIGHT + 24}px`, md: 3 },
        }}
      >
        <Outlet />
      </Container>

      <Paper
        elevation={3}
        sx={{ position: 'fixed', left: 0, right: 0, bottom: 0, display: { xs: 'block', md: 'none' } }}
      >
        <BottomNavigation
          showLabels
          value={location.pathname}
          onChange={(_, path) => navigate(path)}
          sx={{ height: BOTTOM_NAV_HEIGHT }}
        >
          {navItems.map(({ label, path, icon: Icon, ready }) => (
            <BottomNavigationAction
              key={path}
              label={label}
              value={path}
              icon={<Icon />}
              disabled={!ready}
              sx={{ '&.Mui-disabled': { opacity: 0.4 } }}
            />
          ))}
        </BottomNavigation>
      </Paper>
    </Box>
  )
}
