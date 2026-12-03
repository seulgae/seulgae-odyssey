import { apiDelete, apiGet, apiPatch, apiPost, apiPut, apiRequest } from './client.js'

// 인증
export const fetchMe = () => apiRequest('GET', '/api/v1/auth/me', { silent401: true })
export const login = (loginId, password) =>
  apiRequest('POST', '/api/v1/auth/login', { body: { loginId, password }, silent401: true })
export const signup = (form) => apiRequest('POST', '/api/v1/auth/signup', { body: form, silent401: true })
export const logout = () => apiRequest('POST', '/api/v1/auth/logout', { silent401: true })

// 대시보드
export const fetchDashboard = () => apiGet('/api/v1/dashboard')

// 해야 할 일
export const fetchTodos = () => apiGet('/api/v1/todos')
export const createTodo = (form) => apiPost('/api/v1/todos', form)
export const updateTodo = (id, form) => apiPut(`/api/v1/todos/${id}`, form)
export const setTodoCompleted = (id, completed) => apiPatch(`/api/v1/todos/${id}/completed`, { completed })
export const deleteTodo = (id) => apiDelete(`/api/v1/todos/${id}`)
export const deleteSelectedTodos = (ids) => apiPost('/api/v1/todos/bulk-delete', { ids })
export const holdTodo = (id, held, reason) => apiPatch(`/api/v1/todos/${id}/hold`, { held, reason: reason ?? null })
export const saveCompletionNote = (id, note) => apiPut(`/api/v1/todos/${id}/completion-note`, { note })
export const fetchTodoFeedbackPrompt = () => apiGet('/api/v1/todos/feedback-prompt')
export const applyTodoFeedback = (rawText) => apiPost('/api/v1/todos/feedback', { rawText })

// 학습 진도
export const fetchStudies = () => apiGet('/api/v1/studies')
export const createStudy = (form) => apiPost('/api/v1/studies', form)
export const updateStudy = (id, form) => apiPut(`/api/v1/studies/${id}`, form)
export const setStudyProgress = (id, currentAmount) =>
  apiPatch(`/api/v1/studies/${id}/progress`, { currentAmount })
export const deleteStudy = (id) => apiDelete(`/api/v1/studies/${id}`)
export const deleteSelectedStudies = (ids) => apiPost('/api/v1/studies/bulk-delete', { ids })

// 회사 지원 현황
export const fetchJobs = () => apiGet('/api/v1/job-applications')
export const createJob = (form) => apiPost('/api/v1/job-applications', form)
export const updateJob = (id, form) => apiPut(`/api/v1/job-applications/${id}`, form)
export const setJobStatus = (id, status) => apiPatch(`/api/v1/job-applications/${id}/status`, { status })
export const deleteJob = (id) => apiDelete(`/api/v1/job-applications/${id}`)

// AI 결과 붙여넣기 (target: TODO / STUDY / JOB_APPLICATION — 화면별 전용 프롬프트)
export const fetchImportPrompt = (target) => apiGet(`/api/v1/imports/prompt?target=${target}`)
export const previewImport = (target, rawText) => apiPost(`/api/v1/imports/preview?target=${target}`, { rawText })
export const applyImport = (target, rawText) => apiPost(`/api/v1/imports?target=${target}`, { rawText })

// 문제집 서재 (학습 목록)
export const fetchBooks = ({ q = '', category = '', scope = 'all', sort = 'latest', page = 0 } = {}) => {
  const params = new URLSearchParams({ scope, sort, page: String(page) })
  if (q) params.set('q', q)
  if (category) params.set('category', category)
  return apiGet(`/api/v1/books?${params}`)
}
export const fetchMyBookIds = ({ q = '', category = '' } = {}) => {
  const params = new URLSearchParams()
  if (q) params.set('q', q)
  if (category) params.set('category', category)
  return apiGet(`/api/v1/books/mine-ids?${params}`)
}
export const deleteSelectedBooks = (ids) => apiPost('/api/v1/books/bulk-delete', { ids })
export const fetchBookPrompt = () => apiGet('/api/v1/books/prompt')
export const previewBook = (markdown) => apiPost('/api/v1/books/preview', { markdown })
export const createBook = (markdown, subscribe) => apiPost('/api/v1/books', { markdown, subscribe })
export const fetchBook = (id) => apiGet(`/api/v1/books/${id}`)
export const fetchChapter = (id, seq) => apiGet(`/api/v1/books/${id}/chapters/${seq}`)
export const updateBook = (id, form) => apiPatch(`/api/v1/books/${id}`, form)
export const deleteBook = (id) => apiDelete(`/api/v1/books/${id}`)
export const subscribeBook = (id) => apiPost(`/api/v1/books/${id}/subscription`)
export const unsubscribeBook = (id) => apiDelete(`/api/v1/books/${id}/subscription`)
export const submitAnswer = (questionId, body) => apiPut(`/api/v1/books/questions/${questionId}/answer`, body)
export const fetchGradingPrompt = (id, chapter) =>
  apiGet(`/api/v1/books/${id}/grading-prompt${chapter ? `?chapter=${chapter}` : ''}`)
export const applyGrades = (id, rawText) => apiPost(`/api/v1/books/${id}/grades`, { rawText })
export const fetchBookMemos = (id) => apiGet(`/api/v1/books/${id}/memos`)
export const createBookMemo = (id, body) => apiPost(`/api/v1/books/${id}/memos`, body)
export const deleteBookMemo = (memoId) => apiDelete(`/api/v1/books/memos/${memoId}`)

// 채용 공고 (공용)
export const fetchJobPostings = (params) => apiGet(`/api/v1/job-postings?${params}`)
export const fetchPostingDeadlines = (monthStart) => apiGet(`/api/v1/job-postings/deadlines?monthStart=${monthStart}`)
export const fetchJobFilter = () => apiGet('/api/v1/job-postings/filter')
export const createJobPrompt = (filter) => apiPost('/api/v1/job-postings/prompt', filter)
export const previewJobPostings = (rawText) => apiPost('/api/v1/job-postings/preview', { rawText })
export const importJobPostings = (rawText) => apiPost('/api/v1/job-postings', { rawText })
export const deleteJobPosting = (id) => apiDelete(`/api/v1/job-postings/${id}`)
export const applyJobPosting = (id, status) => apiPost(`/api/v1/job-postings/${id}/application`, { status })
export const unapplyJobPosting = (id) => apiDelete(`/api/v1/job-postings/${id}/application`)

// 알림 (벨 목록·설정) · 모바일 푸시 기기
export const fetchNotifications = (page = 0) => apiGet(`/api/v1/notifications?page=${page}`)
export const markNotificationRead = (id) => apiPatch(`/api/v1/notifications/${id}/read`)
export const markAllNotificationsRead = () => apiPatch('/api/v1/notifications/read-all')
export const sendTestNotification = () => apiPost('/api/v1/notifications/test')
export const fetchNotificationSettings = () => apiGet('/api/v1/notification-settings')
export const saveNotificationSettings = (settings) => apiPut('/api/v1/notification-settings', settings)
export const registerPushDevice = (device) => apiPost('/api/v1/push-devices', device)
export const unregisterPushDevice = (token) => apiDelete(`/api/v1/push-devices?token=${encodeURIComponent(token)}`)
export const fetchPushConfig = () => apiGet('/api/v1/push/config')

// 업계 기사 스크랩·토론
export const fetchArticles = () => apiGet('/api/v1/articles')
export const fetchArticle = (id) => apiGet(`/api/v1/articles/${id}`)
export const fetchArticleFindPrompt = (keywords, days) => apiPost('/api/v1/articles/find-prompt', { keywords, days })
export const previewArticles = (rawText) => apiPost('/api/v1/articles/preview', { rawText })
export const pickArticle = (rawText, number) => apiPost('/api/v1/articles', { rawText, number })
export const saveArticleComment = (id, comment) => apiPut(`/api/v1/articles/${id}/comment`, { comment })
export const addArticleMessage = (id, content) => apiPost(`/api/v1/articles/${id}/messages`, { content })
export const deleteArticleMessage = (id, messageId) => apiDelete(`/api/v1/articles/${id}/messages/${messageId}`)
export const fetchArticleDiscussionPrompt = (id) => apiGet(`/api/v1/articles/${id}/discussion-prompt`)
export const addArticleAiReply = (id, rawText) => apiPost(`/api/v1/articles/${id}/ai-reply`, { rawText })
export const deleteArticle = (id) => apiDelete(`/api/v1/articles/${id}`)

// 장애 과제 (SM 유지보수 실습)
export const fetchIncidentCreatePrompt = (type, difficulty, focus, sourceTodoId) =>
  apiPost('/api/v1/dev-incidents/create-prompt', { type, difficulty, focus, sourceTodoId })
export const createIncident = (type, difficulty, rawText, sourceTodoId) =>
  apiPost('/api/v1/dev-incidents', { type, difficulty, rawText, sourceTodoId })
export const fetchIncidentsBySource = (todoId) => apiGet(`/api/v1/dev-incidents/by-source/${todoId}`)
export const fetchIncidentByTodo = (todoId) => apiGet(`/api/v1/dev-incidents/by-todo/${todoId}`)
export const moveIncidentStage = (id, stage) => apiPatch(`/api/v1/dev-incidents/${id}/stage`, { stage })
export const saveIncidentReport = (id, report) => apiPut(`/api/v1/dev-incidents/${id}/report`, report)
export const openIncidentHint = (id) => apiPost(`/api/v1/dev-incidents/${id}/hints`)
export const fetchIncidentVerifyPrompt = (id) => apiGet(`/api/v1/dev-incidents/${id}/verify-prompt`)
export const applyIncidentVerification = (id, rawText) => apiPost(`/api/v1/dev-incidents/${id}/verification`, { rawText })

// 문제집 오답 노트
export const fetchWrongNotes = (bookId) => apiGet(`/api/v1/books/${bookId}/wrong-notes`)
export const saveWrongNote = (bookId, questionId, note) => apiPut(`/api/v1/books/${bookId}/wrong-notes/${questionId}`, { note })
export const fetchWrongNotePrompt = (bookId, all) => apiGet(`/api/v1/books/${bookId}/wrong-notes/supplement-prompt?all=${all}`)
export const applyWrongNoteSupplement = (bookId, rawText) => apiPost(`/api/v1/books/${bookId}/wrong-notes/supplement`, { rawText })
