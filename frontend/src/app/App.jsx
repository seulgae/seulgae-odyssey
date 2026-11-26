import CircularProgress from '@mui/material/CircularProgress'
import CssBaseline from '@mui/material/CssBaseline'
import Stack from '@mui/material/Stack'
import { ThemeProvider } from '@mui/material/styles'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import AuthProvider from '../auth/AuthProvider.jsx'
import { useAuth } from '../auth/authContext.js'
import AppLayout from '../components/layout/AppLayout.jsx'
import DashboardPage from '../pages/DashboardPage.jsx'
import JobsPage from '../pages/JobsPage.jsx'
import LandingPage from '../pages/LandingPage.jsx'
import StudiesPage from '../pages/StudiesPage.jsx'
import TodosPage from '../pages/TodosPage.jsx'
import theme from './theme.js'

/** 로그인 여부에 따라 첫 화면(로그인 팝업) 또는 대시보드를 보여준다. */
function AppRoutes() {
  const { status } = useAuth()

  if (status === 'loading') {
    return (
      <Stack sx={{ height: '100%', alignItems: 'center', justifyContent: 'center' }}>
        <CircularProgress size={28} />
      </Stack>
    )
  }

  if (status === 'guest') {
    return <LandingPage />
  }

  return (
    <Routes>
      <Route element={<AppLayout />}>
        <Route index element={<DashboardPage />} />
        <Route path="todos" element={<TodosPage />} />
        <Route path="studies" element={<StudiesPage />} />
        <Route path="jobs" element={<JobsPage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  )
}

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
