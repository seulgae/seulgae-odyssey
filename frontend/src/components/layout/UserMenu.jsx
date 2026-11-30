import { useState } from 'react'
import ExpandMoreRounded from '@mui/icons-material/ExpandMoreRounded'
import LogoutOutlined from '@mui/icons-material/LogoutOutlined'
import NotificationsActiveOutlined from '@mui/icons-material/NotificationsActiveOutlined'
import PersonOutlineRounded from '@mui/icons-material/PersonOutlineRounded'
import Avatar from '@mui/material/Avatar'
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
import NotificationSettingsDialog from '../../features/notification/NotificationSettingsDialog.jsx'

/**
 * 상단 왼쪽에서 비회원에게 로그인, 회원에게 프로필과 계정 메뉴를 제공한다.
 * @author seulgae
 * @version 1.0, 공통 원형 프로필 버튼 및 왼쪽 메뉴 정렬
 * @see AppLayout
 */
export default function UserMenu() {
  const { member, logout, isMember, openLogin } = useAuth()
  const [anchor, setAnchor] = useState(null)
  const [settingsOpen, setSettingsOpen] = useState(false)
  const initial = member?.nickname?.slice(0, 1) ?? '?'

  /**
   * 로그인 팝업 또는 현재 프로필 버튼에 연결된 메뉴를 연다.
   * @param {React.MouseEvent<HTMLButtonElement>} event 프로필 버튼 클릭 이벤트
   */
  const open = (event) => {
    if (isMember) setAnchor(event.currentTarget)
    else openLogin()
  }

  return (
    <>
      <ButtonBase
        onClick={open}
        aria-label={isMember ? '내 메뉴' : '로그인'}
        aria-haspopup={isMember ? 'menu' : undefined}
        aria-expanded={isMember ? Boolean(anchor) : undefined}
        sx={{
          borderRadius: 99,
          minHeight: 44,
          maxWidth: '100%',
          px: 0.5,
          pr: 1.25,
          gap: 1.125,
          '&:hover': { bgcolor: alpha(tokens.accent, 0.09) },
          '&:focus-visible': { outline: `2px solid ${tokens.accent}`, outlineOffset: 2 },
        }}
      >
        <Avatar aria-hidden="true" sx={{
          width: 38,
          height: 38,
          flexShrink: 0,
          bgcolor: isMember ? 'primary.dark' : alpha(tokens.accent, 0.12),
          color: isMember ? 'primary.contrastText' : 'primary.dark',
          fontSize: 16,
          fontWeight: 750,
        }}>
          {isMember ? initial : <PersonOutlineRounded fontSize="small" />}
        </Avatar>
        <Typography component="span" variant="body2" noWrap sx={{ fontWeight: 700 }}>
          {isMember ? member?.nickname : '로그인'}
        </Typography>
        {isMember && <ExpandMoreRounded aria-hidden="true" sx={{ fontSize: 18, flexShrink: 0, color: 'text.secondary' }} />}
      </ButtonBase>
      <Menu
        anchorEl={anchor}
        open={isMember && Boolean(anchor)}
        onClose={() => setAnchor(null)}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'left' }}
        transformOrigin={{ vertical: 'top', horizontal: 'left' }}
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
            setSettingsOpen(true)
          }}
        >
          <ListItemIcon>
            <NotificationsActiveOutlined fontSize="small" />
          </ListItemIcon>
          알림 설정
        </MenuItem>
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
      {settingsOpen && <NotificationSettingsDialog onClose={() => setSettingsOpen(false)} />}
    </>
  )
}
