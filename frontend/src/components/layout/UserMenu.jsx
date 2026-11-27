import { useState } from 'react'
import LogoutOutlined from '@mui/icons-material/LogoutOutlined'
import Avatar from '@mui/material/Avatar'
import Button from '@mui/material/Button'
import Box from '@mui/material/Box'
import ButtonBase from '@mui/material/ButtonBase'
import Divider from '@mui/material/Divider'
import ListItemIcon from '@mui/material/ListItemIcon'
import Menu from '@mui/material/Menu'
import MenuItem from '@mui/material/MenuItem'
import Typography from '@mui/material/Typography'
import { alpha } from '@mui/material/styles'
import { tokens } from '../../app/theme.js'
import { useAuth } from '../../auth/authContext.js'

export default function UserMenu() {
  const { member, logout, isMember, openLogin } = useAuth()
  const [anchor, setAnchor] = useState(null)
  const initial = member?.nickname?.slice(0, 1) ?? '?'

  // 로그인 전(둘러보기)에는 내 메뉴 대신 로그인 버튼
  if (!isMember) {
    return (
      <Button variant="contained" size="small" onClick={openLogin}>
        로그인
      </Button>
    )
  }

  return (
    <>
      <ButtonBase
        onClick={(event) => setAnchor(event.currentTarget)}
        aria-label="내 메뉴"
        sx={{
          borderRadius: 99,
          p: 0.5,
          pr: { xs: 0.5, sm: 1.5 },
          gap: 1,
          bgcolor: alpha(tokens.accent, 0.08),
          '&:hover': { bgcolor: alpha(tokens.accent, 0.14) },
        }}
      >
        <Avatar sx={{ width: 32, height: 32, bgcolor: 'primary.main', fontSize: 15, fontWeight: 700 }}>
          {initial}
        </Avatar>
        <Typography variant="body2" sx={{ fontWeight: 600, display: { xs: 'none', sm: 'block' } }}>
          {member?.nickname}
        </Typography>
      </ButtonBase>
      <Menu
        anchorEl={anchor}
        open={Boolean(anchor)}
        onClose={() => setAnchor(null)}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}
        transformOrigin={{ vertical: 'top', horizontal: 'right' }}
        slotProps={{ paper: { sx: { mt: 1, minWidth: 200, borderRadius: 3 } } }}
      >
        <Box sx={{ px: 2, py: 1 }}>
          <Typography variant="subtitle2">{member?.nickname} 님</Typography>
          <Typography variant="caption" color="text.secondary">
            {member?.loginType === 'KAKAO' ? '카카오 계정' : `@${member?.loginId}`}
          </Typography>
        </Box>
        <Divider />
        <MenuItem
          onClick={() => {
            setAnchor(null)
            logout()
          }}
        >
          <ListItemIcon>
            <LogoutOutlined fontSize="small" />
          </ListItemIcon>
          로그아웃
        </MenuItem>
      </Menu>
    </>
  )
}
