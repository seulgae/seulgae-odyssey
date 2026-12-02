import CircularProgress from '@mui/material/CircularProgress'
import CssBaseline from '@mui/material/CssBaseline'
import Stack from '@mui/material/Stack'
import { ThemeProvider } from '@mui/material/styles'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import AuthProvider from '../auth/AuthProvider.jsx'
import { useAuth } from '../auth/authContext.js'
import AppLayout from '../components/layout/AppLayout.jsx'
import LoginModal from '../features/auth/LoginModal.jsx'
import ArticleDetailPage from '../pages/ArticleDetailPage.jsx'
import ArticlesPage from '../pages/ArticlesPage.jsx'
import BookReaderPage from '../pages/BookReaderPage.jsx'
import BooksPage from '../pages/BooksPage.jsx'
import DashboardPage from '../pages/DashboardPage.jsx'
import DevAssignmentsPage from '../pages/DevAssignmentsPage.jsx'
import DevAssignmentDetailPage from '../pages/DevAssignmentDetailPage.jsx'
import JobPostingsPage from '../pages/JobPostingsPage.jsx'
import JobsPage from '../pages/JobsPage.jsx'
import PomodoroPage from '../pages/PomodoroPage.jsx'
import StudiesPage from '../pages/StudiesPage.jsx'
import TodosPage from '../pages/TodosPage.jsx'
import WrongNotesPage from '../pages/WrongNotesPage.jsx'
import theme from './theme.js'

/**
 * 공통 레이아웃과 로그인 팝업을 사용하는 화면 경로를 구성한다.
 * @author seulgae
 * @version 1.2, 오답 노트 경로 등록
 * @see PomodoroPage
 */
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
          <Route path="today-todos" element={<TodosPage key="today" upcomingOnly />} />
          <Route path="todos" element={<TodosPage key="planner" />} />
          <Route path="dev-assignments" element={<DevAssignmentsPage />} />
          <Route path="dev-assignments/:todoId" element={<DevAssignmentDetailPage />} />
          <Route path="books" element={<BooksPage />} />
          <Route path="books/:bookId" element={<BookReaderPage />} />
          <Route path="books/:bookId/wrong-notes" element={<WrongNotesPage />} />
          <Route path="studies" element={<StudiesPage />} />
          <Route path="postings" element={<JobPostingsPage />} />
          <Route path="jobs" element={<JobsPage />} />
          <Route path="articles" element={<ArticlesPage />} />
          <Route path="articles/:articleId" element={<ArticleDetailPage />} />
          <Route path="pomodoro" element={<PomodoroPage />} />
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
