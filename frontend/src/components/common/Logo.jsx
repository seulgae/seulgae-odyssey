import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import { useLocation } from 'react-router-dom'
import { isActivePath, navItems } from '../layout/navItems.js'

/**
 * 현재 메뉴 또는 지정한 문구를 표시하며, 상단에서는 나침반과 함께 보여주는 워드마크.
 * @author seulgae
 * @version 1.0, 상단 나침반 워드마크와 메뉴 인자 배치 개선
 * @see AppLayout
 */
export default function Logo({ label, color = 'text.primary', accent = 'primary.main', withCompass = false }) {
  const { pathname } = useLocation()
  const page = label ?? navItems.find(({ path }) => isActivePath(path, pathname))?.label ?? '홈'

  if (withCompass) {
    return (
      <Box component="span" sx={{ display: 'inline-flex', alignItems: 'center', gap: { xs: 1, md: 1.25 } }}>
        <Box
          component="img"
          src="/icons/icon.svg"
          alt=""
          sx={{
            display: 'block',
            width: { xs: 36, md: 42 },
            height: { xs: 36, md: 42 },
            flexShrink: 0,
            borderRadius: '12px',
            boxShadow: '0 3px 8px #274c3d24',
          }}
        />
        <Box component="span" sx={{ display: 'flex', flexDirection: 'column', gap: '3px', minWidth: 0 }}>
          <Typography component="span" sx={{
            color, fontSize: { xs: 21, md: 24 }, fontWeight: 800, letterSpacing: '-0.055em', lineHeight: 1,
          }}>
            odyssey
          </Typography>
          <Typography component="span" sx={{
            color: accent, fontSize: '0.75rem', fontWeight: 650, letterSpacing: '-0.015em', lineHeight: 1.2,
          }}>
            ({page});
          </Typography>
        </Box>
      </Box>
    )
  }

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
