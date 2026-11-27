import { useState } from 'react'
import BottomNavigation from '@mui/material/BottomNavigation'
import BottomNavigationAction from '@mui/material/BottomNavigationAction'
import Box from '@mui/material/Box'
import Paper from '@mui/material/Paper'
import { useLocation, useNavigate } from 'react-router-dom'
import { tokens } from '../../app/theme.js'
import ExploreSheet from './ExploreSheet.jsx'
import { exploreItems, isActivePath, mobileItems } from './navItems.js'

/**
 * 모바일 하단 탭. 가운데는 동그란 오디세이 버튼이며, 누르면 학습 목록 / 채용 공고 시트가 열린다.
 * @author seulgae
 * @version 1.1, 가운데 오디세이 버튼
 */
export default function MobileNav() {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const [exploreOpen, setExploreOpen] = useState(false)
  const exploring = exploreItems.some((item) => isActivePath(item.path, pathname))
  const current = exploring
    ? '#explore'
    : (mobileItems.find((item) => !item.center && isActivePath(item.path, pathname))?.path ?? false)

  return (
    <>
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
          overflow: 'visible',
          pb: 'env(safe-area-inset-bottom)',
        }}
      >
        <BottomNavigation
          showLabels
          value={current}
          onChange={(_, path) => (path === '#explore' ? setExploreOpen(true) : navigate(path))}
          sx={{
            height: tokens.bottomNavHeight,
            overflow: 'visible',
            '& .MuiBottomNavigationAction-root': { color: 'text.secondary', minWidth: 0 },
            '& .Mui-selected': { color: 'primary.main' },
            '& .MuiBottomNavigationAction-label.Mui-selected': { fontSize: '0.75rem', fontWeight: 700 },
          }}
        >
          {mobileItems.map((item) =>
            item.center ? (
              <BottomNavigationAction
                key={item.path}
                value={item.path}
                aria-label="오디세이 탐색 (학습 목록, 채용 공고)"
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
      <ExploreSheet open={exploreOpen} onClose={() => setExploreOpen(false)} />
    </>
  )
}
