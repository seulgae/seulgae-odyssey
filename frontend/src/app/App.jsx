import CircularProgress from '@mui/material/CircularProgress'
import CssBaseline from '@mui/material/CssBaseline'
import Stack from '@mui/material/Stack'
import { ThemeProvider } from '@mui/material/styles'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import AuthProvider from '../auth/AuthProvider.jsx'
import { useAuth } from '../auth/authContext.js'
import AppLayout from '../components/layout/AppLayout.jsx'
import LoginModal from '../features/auth/LoginModal.jsx'
import BookReaderPage from '../pages/BookReaderPage.jsx'
import BooksPage from '../pages/BooksPage.jsx'
import DashboardPage from '../pages/DashboardPage.jsx'
import JobPostingsPage from '../pages/JobPostingsPage.jsx'
import JobsPage from '../pages/JobsPage.jsx'
import StudiesPage from '../pages/StudiesPage.jsx'
import TodosPage from '../pages/TodosPage.jsx'
import theme from './theme.js'

/** 로그인 여부와 관계없이 대시보드부터 보여준다. 로그인이 필요한 동작을 하면 로그인 팝업이 뜬다. */
function AppRoutes() {
  const { status } = useAuth()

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
          <Route index element={<DashboardPage />} />
          <Route path="todos" element={<TodosPage />} />
          <Route path="books" element={<BooksPage />} />
          <Route path="books/:bookId" element={<BookReaderPage />} />
          <Route path="studies" element={<StudiesPage />} />
          <Route path="postings" element={<JobPostingsPage />} />
          <Route path="jobs" element={<JobsPage />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Route>
      </Routes>
      <LoginModal />
    </>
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
