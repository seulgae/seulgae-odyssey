import { useId } from 'react'
import ChevronRightRounded from '@mui/icons-material/ChevronRightRounded'
import Box from '@mui/material/Box'
import ButtonBase from '@mui/material/ButtonBase'
import Drawer from '@mui/material/Drawer'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { alpha } from '@mui/material/styles'
import { useNavigate } from 'react-router-dom'
import { tokens } from '../../app/theme.js'
import { exploreItems } from './navItems.js'

/**
 * 모바일 하단 오디세이 버튼에서 학습 목록, 채용 공고, 뽀모도로 타이머를 연다.
 * @author seulgae
 * @version 1.0, 탐색 대화상자 제목 연결 및 닫힘 전환 콜백 추가
 * @see MobileNav
 */
export default function ExploreSheet({ open, onClose, onExited }) {
  const navigate = useNavigate()
  const titleId = useId()

  /**
   * 탐색 메뉴를 닫고 선택한 페이지로 이동한다.
   * @param {string} path 이동할 페이지 경로
   */
  const go = (path) => {
    onClose()
    navigate(path)
  }

  return (
    <Drawer
      anchor="bottom"
      open={open}
      onClose={onClose}
      slotProps={{
        transition: { onExited },
        paper: {
          'aria-labelledby': titleId,
          sx: {
            borderTopLeftRadius: 20,
            borderTopRightRadius: 20,
            px: 2,
            pt: 1.5,
            pb: `calc(16px + env(safe-area-inset-bottom))`,
          },
        },
      }}
    >
      <Box sx={{ width: 40, height: 4, borderRadius: 2, bgcolor: tokens.line, mx: 'auto', mb: 2 }} />
      <Typography id={titleId} variant="subtitle2" color="text.secondary" sx={{ px: 0.5, mb: 1 }}>
        오디세이 탐색
      </Typography>
      <Stack spacing={1}>
        {exploreItems.map(({ label, description, path, icon: Icon }) => (
          <ButtonBase
            key={path}
            onClick={() => go(path)}
            sx={{
              justifyContent: 'flex-start',
              textAlign: 'left',
              gap: 1.5,
              p: 1.75,
              borderRadius: `${tokens.radiusBlock}px`,
              border: 1,
              borderColor: 'divider',
            }}
          >
            <Box
              sx={{
                width: 44,
                height: 44,
                borderRadius: '50%',
                display: 'grid',
                placeItems: 'center',
                bgcolor: alpha(tokens.accent, 0.1),
                color: 'primary.main',
                flexShrink: 0,
              }}
            >
              <Icon />
            </Box>
            <Box sx={{ flex: 1, minWidth: 0 }}>
              <Typography sx={{ fontWeight: 700 }}>{label}</Typography>
              <Typography variant="body2" color="text.secondary">
                {description}
              </Typography>
            </Box>
            <ChevronRightRounded color="action" />
          </ButtonBase>
        ))}
      </Stack>
    </Drawer>
  )
}
