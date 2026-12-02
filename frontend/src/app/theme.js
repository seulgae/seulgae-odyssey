import { alpha, createTheme } from '@mui/material/styles'

/**
 * 디자인 토큰 — "잔잔한 바다" 테마
 * - 채도를 한 단계 낮춘 파랑 + 푸른 기가 도는 회색 배경. 글을 오래 읽는 화면에서 눈이 편하도록.
 * - 색 규칙: 파랑 = 행동·진행, 빨강(danger) = 틀림·위험, 초록(success) = 완료, 주황(warning) = 보류·주의
 * - 화면에서는 색 값을 직접 쓰지 말고 아래 토큰(또는 palette 이름)을 쓴다.
 * - 데스크톱 배치: 관리자 대시보드형 (사이드바 + 둥근 본문 영역)
 */
export const tokens = {
  bg: '#f3f6f9',
  surface: '#ffffff',
  surfaceSoft: '#f5f8fb', // 카드 안의 옅은 칸
  content: '#eff4f8', // 데스크톱 본문 영역 배경
  line: '#dde6ee',
  text: '#1b2b3a',
  muted: '#5f7282',
  accent: '#2b6cb0',
  accentInk: '#1f4e80',
  accentLight: '#7fb2de',
  accentSoft: '#e8f0f9', // 선택·강조 배경
  accentLine: '#cddcec',
  navy: '#1e3550',
  danger: '#c2453d',
  dangerInk: '#9b322b',
  dangerSoft: '#fbefee',
  dangerLine: '#f1d6d3',
  success: '#2f8a5b',
  successInk: '#22683f',
  successSoft: '#eaf5ee',
  warning: '#b7791f',
  warningSoft: '#fbf3e4',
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
    error: { main: tokens.danger, dark: tokens.dangerInk, light: tokens.dangerLine, contrastText: '#fff' },
    success: { main: tokens.success, dark: tokens.successInk, light: tokens.successSoft, contrastText: '#fff' },
    warning: { main: tokens.warning, dark: '#8a5a14', light: tokens.warningSoft, contrastText: '#fff' },
    info: { main: tokens.accent, dark: tokens.accentInk, light: tokens.accentSoft, contrastText: '#fff' },
    background: { default: tokens.bg, paper: tokens.surface },
    text: { primary: tokens.text, secondary: tokens.muted },
    divider: tokens.line,
  },
  shape: { borderRadius: tokens.radiusBlock },
  typography: {
    fontFamily:
      '"Pretendard Variable", Pretendard, -apple-system, BlinkMacSystemFont, "Segoe UI", "Noto Sans KR", "Malgun Gothic", sans-serif',
    // 글자 위계: 페이지 제목(h5) → 카드 제목(h6·subtitle1) → 본문(body1·body2) → 보조(caption)
    h4: { fontWeight: 700, letterSpacing: '-0.02em' },
    h5: { fontWeight: 700, fontSize: '1.375rem', letterSpacing: '-0.02em', lineHeight: 1.35 },
    h6: { fontWeight: 700, fontSize: '1.0625rem', letterSpacing: '-0.01em', lineHeight: 1.4 },
    subtitle1: { fontWeight: 700, fontSize: '1rem', lineHeight: 1.45 },
    subtitle2: { fontWeight: 600, fontSize: '0.875rem', lineHeight: 1.45 },
    body1: { lineHeight: 1.65 },
    body2: { lineHeight: 1.6 },
    caption: { lineHeight: 1.5 },
    button: { fontWeight: 600 },
  },
  components: {
    // MUI 9 의 Typography 는 color 에 'error' 같은 팔레트 이름만 받는다.
    // 화면 곳곳에서 쓰는 'text.secondary' 같은 점 표기도 실제 색이 되도록 여기서 맞춘다.
    MuiTypography: {
      variants: ['text.secondary', 'text.primary', 'primary.dark', 'primary.main', 'error.dark', 'error.main',
        'success.main', 'success.dark', 'warning.dark']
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
        body: { WebkitFontSmoothing: 'antialiased', backgroundColor: tokens.bg },
        '::selection': { backgroundColor: alpha(tokens.accent, 0.18) },
      },
    },
    MuiCard: {
      defaultProps: { elevation: 0 },
      styleOverrides: {
        root: {
          borderRadius: tokens.radiusCard,
          border: `1px solid ${tokens.line}`,
          boxShadow: `0 1px 2px ${alpha(tokens.navy, 0.04)}, 0 4px 14px ${alpha(tokens.navy, 0.04)}`,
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
      styleOverrides: {
        root: { textTransform: 'none', borderRadius: 10 },
        outlined: { borderColor: tokens.accentLine, '&:hover': { borderColor: tokens.accent, backgroundColor: tokens.accentSoft } },
      },
    },
    MuiChip: {
      styleOverrides: { root: { fontWeight: 600 } },
    },
    MuiAlert: {
      styleOverrides: { root: { borderRadius: tokens.radiusBlock } },
    },
    MuiOutlinedInput: {
      styleOverrides: {
        root: {
          backgroundColor: tokens.surface,
          '& .MuiOutlinedInput-notchedOutline': { borderColor: tokens.line },
          '&:hover .MuiOutlinedInput-notchedOutline': { borderColor: tokens.accentLight },
        },
      },
    },
    MuiDialog: {
      styleOverrides: { paper: { borderRadius: tokens.radiusCard } },
    },
    MuiLinearProgress: {
      styleOverrides: {
        root: { height: 8, borderRadius: 99, backgroundColor: tokens.accentSoft },
        bar: { borderRadius: 99 },
      },
    },
    MuiTextField: {
      defaultProps: { fullWidth: true, size: 'small' },
    },
  },
})

export default theme
