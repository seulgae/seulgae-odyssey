import Typography from '@mui/material/Typography'
import { tokens } from '../../app/theme.js'

/** 포트폴리오의 `gth(portfolio);` 로고와 같은 코드 스타일 워드마크 */
export default function Logo({ size = 22, color = 'text.primary' }) {
  return (
    <Typography
      component="span"
      sx={{ fontFamily: tokens.fontMono, fontWeight: 700, fontSize: size, color, letterSpacing: '-0.02em' }}
    >
      odyssey
      <Typography component="span" sx={{ font: 'inherit', color: 'primary.main' }}>
        (home)
      </Typography>
      ;
    </Typography>
  )
}
