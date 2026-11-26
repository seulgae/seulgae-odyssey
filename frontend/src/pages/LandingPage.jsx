import Box from '@mui/material/Box'
import { alpha } from '@mui/material/styles'
import { tokens } from '../app/theme.js'
import AuthDialog from '../features/auth/AuthDialog.jsx'

/** 로그인 전 첫 화면: 배경 위에 로그인/회원가입 팝업만 띄운다. */
export default function LandingPage() {
  return (
    <Box
      sx={{
        minHeight: '100%',
        background: `radial-gradient(circle at 15% 20%, ${alpha(tokens.accentLight, 0.25)}, transparent 45%),
                     radial-gradient(circle at 85% 80%, ${alpha(tokens.accent, 0.2)}, transparent 40%),
                     ${tokens.bg}`,
      }}
    >
      <AuthDialog />
    </Box>
  )
}
