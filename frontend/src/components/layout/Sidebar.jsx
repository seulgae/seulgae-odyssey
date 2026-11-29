import Box from '@mui/material/Box'
import Divider from '@mui/material/Divider'
import List from '@mui/material/List'
import ListItemButton from '@mui/material/ListItemButton'
import ListItemIcon from '@mui/material/ListItemIcon'
import ListItemText from '@mui/material/ListItemText'
import Typography from '@mui/material/Typography'
import { alpha } from '@mui/material/styles'
import { Link as RouterLink, useLocation } from 'react-router-dom'
import { tokens } from '../../app/theme.js'
import BackendStatusCard from '../../features/health/BackendStatusCard.jsx'
import { isActivePath, navGroups } from './navItems.js'

/**
 * 데스크톱 오른쪽 메뉴에서 페이지 링크와 서버 연결 상태를 표시한다.
 * @author seulgae
 * @version 1.0, 오른쪽 사이드 메뉴로 배치
 * @see "AppLayout"
 */
export default function Sidebar() {
  const { pathname } = useLocation()

  return (
    <Box
      component="nav"
      sx={{ height: '100%', display: 'flex', flexDirection: 'column', px: 2, pb: 2, overflowY: 'auto' }}
    >
      {navGroups.map((group, index) => (
        <Box key={group.title}>
          {index > 0 && <Divider sx={{ my: 1.5 }} />}
          <Typography variant="subtitle2" sx={{ px: 1.5, pt: 1, pb: 0.5, color: 'text.primary' }}>
            {group.title}
          </Typography>
          <List disablePadding>
            {group.items.map(({ label, path, icon: Icon }) => {
              const selected = isActivePath(path, pathname)
              return (
                <ListItemButton
                  key={path}
                  component={RouterLink}
                  to={path}
                  selected={selected}
                  sx={{
                    borderRadius: `${tokens.radiusBlock}px`,
                    mb: 0.5,
                    py: 1.1,
                    color: 'text.secondary',
                    '&.Mui-selected, &.Mui-selected:hover': {
                      bgcolor: alpha(tokens.accent, 0.1),
                      color: 'primary.main',
                      '& .MuiListItemIcon-root': { color: 'primary.main' },
                    },
                    '&:hover': { bgcolor: alpha(tokens.accent, 0.05), color: 'primary.main' },
                  }}
                >
                  <ListItemIcon sx={{ minWidth: 36, color: 'inherit' }}>
                    <Icon fontSize="small" />
                  </ListItemIcon>
                  <ListItemText primary={label} slotProps={{ primary: { fontWeight: selected ? 700 : 500 } }} />
                </ListItemButton>
              )
            })}
          </List>
        </Box>
      ))}
      <Box sx={{ mt: 'auto', pt: 2 }}>
        <BackendStatusCard />
      </Box>
    </Box>
  )
}
