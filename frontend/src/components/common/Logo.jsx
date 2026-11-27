import Typography from '@mui/material/Typography'
import { tokens } from '../../app/theme.js'

/**
 * 현재 페이지 이름을 함수 인자처럼 보여주는 워드마크.
 * @author seulgae
 * @version 1.0, 페이지 이름을 괄호 안에 표시
 * @see AppLayout
 */
export default function Logo({ page = 'home', size = 22, color = 'text.primary' }) {
  return (
    <Typography
      component="span"
      sx={{ fontFamily: tokens.fontMono, fontWeight: 700, fontSize: size, color, letterSpacing: '-0.02em', whiteSpace: 'nowrap' }}
    >
      odyssey
      <Typography component="span" sx={{ font: 'inherit', color: 'primary.main' }}>
        ({page})
      </Typography>
      ;
    </Typography>
  )
}
