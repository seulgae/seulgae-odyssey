import Typography from '@mui/material/Typography'
import { useLocation } from 'react-router-dom'
import { isActivePath, navItems } from '../layout/navItems.js'

/**
 * 지정된 이름 또는 현재 페이지 이름을 함수 인자처럼 보여주는 워드마크.
 * @author seulgae
 * @version 1.0, 인증 팝업에 고정 이름을 지정할 수 있도록 개선
 * @see AppLayout
 */
export default function Logo({ label, color = 'text.primary', accent = 'primary.main' }) {
  const { pathname } = useLocation()
  const page = label ?? navItems.find(({ path }) => isActivePath(path, pathname))?.label ?? '홈'

  return (
    <Typography
      component="span"
      sx={{
        fontWeight: 750,
        fontSize: { xs: 'clamp(14px, 4vw, 18px)', md: 20 },
        lineHeight: 1.2,
        letterSpacing: '-0.015em',
        color,
      }}
    >
      odyssey
      <wbr />
      <Typography component="span" sx={{ font: 'inherit', color: accent }}>
        ({page})
      </Typography>
      ;
    </Typography>
  )
}
