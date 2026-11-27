import Dialog from '@mui/material/Dialog'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import { useAuth } from '../../auth/authContext.js'
import AuthDialog from './AuthDialog.jsx'

/**
 * 로그인·회원가입 팝업. 둘러보다가 추가·수정 같은 동작을 하려 할 때 열린다.
 * 모바일에서는 전체 화면, 데스크톱에서는 대시보드 위에 카드로 뜬다.
 * 열 때마다 새로 그려서 이전 입력값·오류가 남지 않는다.
 * @author seulgae
 * @version 1.0, 데스크톱 인증 팝업 폭 확대
 * @see "AuthProvider.requireLogin"
 * @returns {React.JSX.Element} 로그인 팝업
 */
export default function LoginModal() {
  const { loginOpen, closeLogin } = useAuth()
  const theme = useTheme()
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'))

  return (
    <Dialog
      open={loginOpen}
      onClose={closeLogin}
      fullScreen={fullScreen}
      maxWidth={false}
      slotProps={{
        paper: {
          sx: {
            width: { sm: 'min(520px, calc(100% - 32px))' },
            background: 'transparent',
            boxShadow: 'none',
            m: { sm: 2 },
            overflow: 'visible',
          },
        },
        backdrop: { sx: { backdropFilter: 'blur(3px)', bgcolor: 'rgba(18, 59, 51, 0.28)' } },
      }}
    >
      {loginOpen && <AuthDialog onClose={closeLogin} />}
    </Dialog>
  )
}
