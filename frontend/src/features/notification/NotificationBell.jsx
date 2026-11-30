import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import NotificationsNoneRounded from '@mui/icons-material/NotificationsNoneRounded'
import Badge from '@mui/material/Badge'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Divider from '@mui/material/Divider'
import IconButton from '@mui/material/IconButton'
import MenuItem from '@mui/material/MenuItem'
import MenuList from '@mui/material/MenuList'
import Popover from '@mui/material/Popover'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { fetchNotifications, markAllNotificationsRead, markNotificationRead } from '../../api/odyssey.js'
import { useAuth } from '../../auth/authContext.js'

const POLL_MS = 60_000

function timeLabel(iso) {
  const date = new Date(iso)
  const minutes = Math.round((Date.now() - date.getTime()) / 60000)
  if (minutes < 1) return '방금'
  if (minutes < 60) return `${minutes}분 전`
  if (minutes < 60 * 24) return `${Math.floor(minutes / 60)}시간 전`
  return `${date.getMonth() + 1}월 ${date.getDate()}일`
}

/**
 * 헤더 알림 벨: 안 읽은 수 배지 + 최근 알림 목록 (읽음·모두 읽음·눌러서 이동)
 * 1분마다, 창으로 돌아올 때, 서비스 워커가 푸시를 받았을 때 새로고침한다.
 * 로그인 전에는 숨긴다.
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 */
export default function NotificationBell() {
  const { isMember } = useAuth()
  const navigate = useNavigate()
  const [anchor, setAnchor] = useState(null)
  const [page, setPage] = useState(null)

  const load = useCallback(() => {
    fetchNotifications().then(setPage, () => {})
  }, [])

  useEffect(() => {
    if (!isMember) return undefined
    load()
    const timer = setInterval(load, POLL_MS)
    const onFocus = () => load()
    const onPush = (event) => event.data?.type === 'odsy-push' && load()
    window.addEventListener('focus', onFocus)
    navigator.serviceWorker?.addEventListener('message', onPush)
    return () => {
      clearInterval(timer)
      window.removeEventListener('focus', onFocus)
      navigator.serviceWorker?.removeEventListener('message', onPush)
    }
  }, [isMember, load])

  if (!isMember) return null

  const open = async (item) => {
    setAnchor(null)
    if (!item.read) await markNotificationRead(item.id).catch(() => {})
    load()
    navigate(item.linkPath || '/')
  }

  const readAll = async () => {
    await markAllNotificationsRead().catch(() => {})
    load()
  }

  const unread = page?.unreadCount ?? 0
  const items = page?.items ?? []

  return (
    <>
      <IconButton aria-label={unread > 0 ? `알림 ${unread}개 안 읽음` : '알림'} onClick={(event) => setAnchor(event.currentTarget)}>
        <Badge badgeContent={unread} color="error" max={99}>
          <NotificationsNoneRounded />
        </Badge>
      </IconButton>
      <Popover
        open={Boolean(anchor)}
        anchorEl={anchor}
        onClose={() => setAnchor(null)}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}
        transformOrigin={{ vertical: 'top', horizontal: 'right' }}
        slotProps={{ paper: { sx: { width: 340, maxWidth: 'calc(100vw - 24px)', borderRadius: 3, mt: 1 } } }}
      >
        <Stack direction="row" sx={{ alignItems: 'center', px: 2, py: 1.25 }}>
          <Typography variant="subtitle2" sx={{ flex: 1 }}>
            알림
          </Typography>
          <Button size="small" onClick={readAll} disabled={unread === 0}>
            모두 읽음
          </Button>
        </Stack>
        <Divider />
        {items.length === 0 ? (
          <Typography variant="body2" color="text.secondary" sx={{ p: 3, textAlign: 'center' }}>
            아직 알림이 없어요
          </Typography>
        ) : (
          <MenuList dense={false} sx={{ maxHeight: 420, overflowY: 'auto', py: 0 }}>
            {items.map((item) => (
              <MenuItem
                key={item.id}
                onClick={() => open(item)}
                sx={{ alignItems: 'flex-start', whiteSpace: 'normal', py: 1.25, opacity: item.read ? 0.6 : 1 }}
              >
                <Box
                  sx={{
                    width: 8,
                    height: 8,
                    borderRadius: '50%',
                    bgcolor: item.read ? 'transparent' : 'primary.main',
                    mt: 0.9,
                    mr: 1.25,
                    flexShrink: 0,
                  }}
                />
                <Box sx={{ minWidth: 0 }}>
                  <Typography variant="body2" sx={{ fontWeight: 700 }}>
                    {item.title}
                  </Typography>
                  <Typography variant="body2" color="text.secondary">
                    {item.body}
                  </Typography>
                  <Typography variant="caption" color="text.secondary">
                    {timeLabel(item.createdAt)}
                  </Typography>
                </Box>
              </MenuItem>
            ))}
          </MenuList>
        )}
      </Popover>
    </>
  )
}
