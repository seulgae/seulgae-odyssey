import { apiDelete, apiGet, apiPatch, apiPost, apiPut, apiRequest } from './client.js'

// 인증
export const fetchMe = (options) => apiRequest('GET', '/api/v1/auth/me', { ...options, silent401: true })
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

// 회사 지원 현황
export const fetchJobs = (options) => apiGet('/api/v1/job-applications', options)
export const fetchJobPostingMemo = (postingUrl, signal) =>
  apiRequest('POST', '/api/v1/job-applications/posting-memo', { body: { postingUrl }, signal })
export const createJob = (form) => apiPost('/api/v1/job-applications', form)
export const updateJob = (id, form) => apiPut(`/api/v1/job-applications/${id}`, form)
export const updateJobPostings = (updates) => apiPost('/api/v1/job-applications/bulk-posting-update', { updates })
export const setJobStatus = (id, status) => apiPatch(`/api/v1/job-applications/${id}/status`, { status })
export const deleteJob = (id) => apiDelete(`/api/v1/job-applications/${id}`)

// AI 결과 붙여넣기 (target: TODO)
export const fetchImportPrompt = (target) => apiGet(`/api/v1/imports/prompt?target=${target}`)
export const previewImport = (target, rawText) => apiPost(`/api/v1/imports/preview?target=${target}`, { rawText })
export const applyImport = (target, rawText) => apiPost(`/api/v1/imports?target=${target}`, { rawText })

// 알림 (벨 목록·설정)
export const fetchNotifications = (page = 0) => apiGet(`/api/v1/notifications?page=${page}`)
export const markNotificationRead = (id) => apiPatch(`/api/v1/notifications/${id}/read`)
export const markAllNotificationsRead = () => apiPatch('/api/v1/notifications/read-all')
export const sendTestNotification = () => apiPost('/api/v1/notifications/test')
export const fetchNotificationSettings = () => apiGet('/api/v1/notification-settings')
export const saveNotificationSettings = (settings) => apiPut('/api/v1/notification-settings', settings)
