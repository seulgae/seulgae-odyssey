import Typography from '@mui/material/Typography'

/**
 * 로그인 팝업에서 지정한 문구를 괄호 안에 보여주는 워드마크.
 * @author seulgae
 * @version 1.0, 인증 팝업의 문구를 표시
 * @see AuthDialog
 */
export default function Logo({ label, color = 'text.primary', accent = 'primary.main' }) {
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
        ({label})
      </Typography>
      ;
    </Typography>
  )
}
