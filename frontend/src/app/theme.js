import { alpha, createTheme } from '@mui/material/styles'

/**
 * 디자인 토큰
 * - 색·여백·모서리: 포트폴리오 사이트(seulgae.github.io) 라이트 테마 기준 (teal 포인트)
 * - 데스크톱 배치: 관리자 대시보드형 (좌측 사이드바 + 둥근 본문 영역)
 */
export const tokens = {
  bg: '#f8f9fb',
  surface: '#ffffff',
  surfaceSoft: '#f4f6f8',
  content: '#eef2f6', // 데스크톱 본문 영역 배경
  line: '#e5e8eb',
  text: '#191f28',
  muted: '#6b7684',
  accent: '#0f766e',
  accentInk: '#115e59',
  accentLight: '#14b8a6',
  navy: '#1e293b',
  radiusCard: 16,
  radiusBlock: 12,
  sidebarWidth: 260,
  headerHeight: 64,
  bottomNavHeight: 64,
  fontMono: '"Cascadia Code", Consolas, "D2Coding", monospace',
}

const theme = createTheme({
  palette: {
    primary: { main: tokens.accent, dark: tokens.accentInk, light: tokens.accentLight, contrastText: '#fff' },
    secondary: { main: tokens.navy },
    background: { default: tokens.bg, paper: tokens.surface },
    text: { primary: tokens.text, secondary: tokens.muted },
    divider: tokens.line,
  },
  shape: { borderRadius: tokens.radiusBlock },
  typography: {
    fontFamily:
      '"Pretendard Variable", Pretendard, -apple-system, BlinkMacSystemFont, "Segoe UI", "Noto Sans KR", "Malgun Gothic", sans-serif',
    h4: { fontWeight: 700, letterSpacing: '-0.02em' },
    h5: { fontWeight: 700, letterSpacing: '-0.02em' },
    h6: { fontWeight: 700, letterSpacing: '-0.01em' },
    subtitle1: { fontWeight: 600 },
    subtitle2: { fontWeight: 600 },
    button: { fontWeight: 600 },
  },
  components: {
    // MUI 9 의 Typography 는 color 에 'error' 같은 팔레트 이름만 받는다.
    // 화면 곳곳에서 쓰는 'text.secondary' 같은 점 표기도 실제 색이 되도록 여기서 맞춘다.
    MuiTypography: {
      variants: ['text.secondary', 'text.primary', 'primary.dark', 'primary.main', 'error.dark', 'error.main']
        .map((color) => ({
          props: { color },
          style: ({ theme }) => {
            const [group, shade] = color.split('.')
            return { color: theme.palette[group][shade] }
          },
        })),
    },
    MuiCssBaseline: {
      styleOverrides: {
        body: { WebkitFontSmoothing: 'antialiased' },
      },
    },
    MuiCard: {
      defaultProps: { elevation: 0 },
      styleOverrides: {
        root: {
          borderRadius: tokens.radiusCard,
          border: `1px solid ${tokens.line}`,
          boxShadow: '0 1px 3px #191f280d',
        },
      },
    },
    MuiButtonBase: {
      defaultProps: { disableRipple: true },
      styleOverrides: {
        root: {
          '&.Mui-focusVisible': { outline: `2px solid ${tokens.accent}`, outlineOffset: -2 },
        },
      },
    },
    MuiButton: {
      defaultProps: { disableElevation: true },
      styleOverrides: { root: { textTransform: 'none', borderRadius: 10 } },
    },
    MuiChip: {
      styleOverrides: { root: { fontWeight: 600 } },
    },
    MuiDialog: {
      styleOverrides: { paper: { borderRadius: tokens.radiusCard } },
    },
    MuiLinearProgress: {
      styleOverrides: {
        root: { height: 8, borderRadius: 99, backgroundColor: alpha(tokens.accent, 0.12) },
        bar: { borderRadius: 99 },
      },
    },
    MuiTextField: {
      defaultProps: { fullWidth: true, size: 'small' },
    },
  },
})

export default theme
