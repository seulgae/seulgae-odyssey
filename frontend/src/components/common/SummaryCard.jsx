import Box from '@mui/material/Box'
import ButtonBase from '@mui/material/ButtonBase'
import Typography from '@mui/material/Typography'
import { alpha } from '@mui/material/styles'
import { Link as RouterLink } from 'react-router-dom'
import { tokens } from '../../app/theme.js'

const TONES = {
  teal: {
    background: `linear-gradient(135deg, ${tokens.accentInk}, ${tokens.accent})`,
    color: '#fff',
    sub: alpha('#fff', 0.94),
    iconBg: alpha('#000', 0.15),
    circle: alpha('#fff', 0.12),
  },
  navy: {
    background: `linear-gradient(135deg, ${tokens.navy} 0%, #34506e 120%)`,
    color: '#fff',
    sub: alpha('#fff', 0.75),
    iconBg: alpha('#fff', 0.12),
    circle: alpha(tokens.accentLight, 0.18),
  },
  // 개발 과제 (달력의 개발 과제 기간 색과 같은 보라 계열)
  violet: {
    background: 'linear-gradient(135deg, #1d575c 0%, #3a8f96 120%)',
    color: '#fff',
    sub: alpha('#fff', 0.85),
    iconBg: alpha('#fff', 0.14),
    circle: alpha('#fff', 0.1),
  },
  light: {
    background: tokens.surface,
    color: tokens.text,
    sub: tokens.muted,
    iconBg: alpha(tokens.accent, 0.1),
    circle: alpha(tokens.accent, 0.07),
  },
}

/**
 * 대시보드 상단 요약 카드 (관리자 대시보드의 큰 숫자 카드 + 반투명 원 장식)
 * 누르면 해당 메뉴로 이동한다.
 * @author seulgae
 * @version 1.1, 개발 과제용 보라 톤 추가
 * @see "None"
 */
export default function SummaryCard({ tone = 'teal', icon: Icon, title, value, unit, caption, to }) {
  const t = TONES[tone]
  return (
    <ButtonBase
      component={RouterLink}
      to={to}
      sx={{
        position: 'relative',
        overflow: 'hidden',
        display: 'block',
        width: '100%',
        height: '100%',
        textAlign: 'left',
        p: { xs: 2, md: 2.5 },
        borderRadius: `${tokens.radiusCard}px`,
        background: t.background,
        color: t.color,
        border: tone === 'light' ? `1px solid ${tokens.line}` : 'none',
        transition: 'transform 0.15s ease, box-shadow 0.15s ease',
        '&:hover': { transform: 'translateY(-2px)', boxShadow: `0 8px 22px ${alpha(tokens.navy, 0.12)}` },
        '&::before, &::after': {
          content: '""',
          position: 'absolute',
          borderRadius: '50%',
          background: t.circle,
          pointerEvents: 'none',
        },
        '&::before': { width: 180, height: 180, top: -90, right: -60 },
        '&::after': { width: 140, height: 140, top: -30, right: -100 },
      }}
    >
      {/* 모바일: 아이콘 | 숫자·제목 한 줄 배치 (슬라이드 카드 높이를 낮게), sm 이상: 세로 배치 */}
      <Box
        sx={{
          display: 'flex',
          flexDirection: { xs: 'row', sm: 'column' },
          alignItems: { xs: 'center', sm: 'flex-start' },
          gap: { xs: 2, sm: 0 },
        }}
      >
        <Box
          sx={{
            width: { xs: 48, sm: 40 },
            height: { xs: 48, sm: 40 },
            flexShrink: 0,
            borderRadius: 2.5,
            display: 'grid',
            placeItems: 'center',
            bgcolor: t.iconBg,
            color: tone === 'light' ? 'primary.main' : 'inherit',
            mb: { sm: 2 },
          }}
        >
          {Icon && <Icon />}
        </Box>
        <Box sx={{ minWidth: 0 }}>
          <Typography sx={{ fontSize: { xs: 28, md: 32 }, fontWeight: 700, lineHeight: 1.2, letterSpacing: '-0.02em' }}>
            {value}
            {unit && (
              <Typography component="span" sx={{ fontSize: 16, fontWeight: 700, ml: 0.5 }}>
                {unit}
              </Typography>
            )}
          </Typography>
          <Typography sx={{ mt: 0.5, fontWeight: 600, fontSize: '1rem' }}>{title}</Typography>
          {caption && <Typography sx={{ mt: 0.25, color: t.sub, fontSize: '0.875rem', lineHeight: 1.5 }}>{caption}</Typography>}
        </Box>
      </Box>
    </ButtonBase>
  )
}
