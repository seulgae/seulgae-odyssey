import BottomNavigation from '@mui/material/BottomNavigation'
import BottomNavigationAction from '@mui/material/BottomNavigationAction'
import Paper from '@mui/material/Paper'
import { useLocation, useNavigate } from 'react-router-dom'
import { tokens } from '../../app/theme.js'
import { isActivePath, navItems } from './navItems.js'

/** 모바일 하단 탭 (포트폴리오 모바일 하단 메뉴와 같은 아이콘 + 라벨 구성) */
export default function MobileNav() {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const current = navItems.find((item) => isActivePath(item.path, pathname))?.path ?? false

  return (
    <Paper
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
        pb: 'env(safe-area-inset-bottom)',
      }}
    >
      <BottomNavigation
        showLabels
        value={current}
        onChange={(_, path) => navigate(path)}
        sx={{
          height: tokens.bottomNavHeight,
          '& .MuiBottomNavigationAction-root': { color: 'text.secondary', minWidth: 0 },
          '& .Mui-selected': { color: 'primary.main' },
          '& .MuiBottomNavigationAction-label.Mui-selected': { fontSize: '0.75rem', fontWeight: 700 },
        }}
      >
        {navItems.map(({ short, path, icon: Icon }) => (
          <BottomNavigationAction key={path} label={short} value={path} icon={<Icon />} />
        ))}
      </BottomNavigation>
    </Paper>
  )
}
