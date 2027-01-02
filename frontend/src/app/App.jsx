import { lazy, Suspense } from 'react'
import CircularProgress from '@mui/material/CircularProgress'
import CssBaseline from '@mui/material/CssBaseline'
import Stack from '@mui/material/Stack'
import { ThemeProvider } from '@mui/material/styles'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import AuthProvider from '../auth/AuthProvider.jsx'
import { useAuth } from '../auth/authContext.js'
import AppLayout from '../components/layout/AppLayout.jsx'
import LoginModal from '../features/auth/LoginModal.jsx'
import { researchEnabled } from '../components/layout/navItems.js'
import DashboardPage from '../pages/DashboardPage.jsx'
import JobsPage from '../pages/JobsPage.jsx'
import TodosPage from '../pages/TodosPage.jsx'
import { packagedAndroid } from '../offline/storage.js'
import theme from './theme.js'

const ResearchPage = lazy(() => import('../pages/ResearchPage.jsx'))

/**
 * 공통 레이아웃과 로그인 팝업을 사용하는 화면 경로를 구성한다.
 * @author seulgae
 * @version 1.4, 할 일만 남김 (뽀모도로 제거)
 * @see TodosPage
 */
function AppRoutes() {
  const { status, offline } = useAuth()

  if (status === 'loading') {
    return (
      <Stack sx={{ height: '100%', alignItems: 'center', justifyContent: 'center' }}>
        <CircularProgress size={28} />
      </Stack>
    )
  }

  return (
    <>
      <Routes>
        <Route element={<AppLayout />}>
          <Route index element={offline ? <Navigate to="/research" replace /> : <DashboardPage />} />
          {!offline && (
            <>
              <Route path="today-todos" element={<TodosPage key="today" upcomingOnly />} />
              <Route path="todos" element={<TodosPage key="planner" />} />
            </>
          )}
          {(!offline || packagedAndroid) && <Route path="jobs" element={<JobsPage />} />}
          {researchEnabled && (
            <Route path="research/*" element={<Suspense fallback={<CircularProgress size={28} />}><ResearchPage /></Suspense>} />
          )}
          <Route path="*" element={<Navigate to="/" replace />} />
        </Route>
      </Routes>
      <LoginModal />
    </>
  )
}

/**
 * 오디세이 화면에 테마, 라우팅, 로그인 상태를 제공한다.
 * @author seulgae
 * @version 1.0, 화면 경로 구성 제공
 * @see AppRoutes
 */
export default function App() {
  return (
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <BrowserRouter>
        <AuthProvider>
          <AppRoutes />
        </AuthProvider>
      </BrowserRouter>
    </ThemeProvider>
  )
}
