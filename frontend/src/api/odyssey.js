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

// 학습 진도
export const fetchStudies = () => apiGet('/api/v1/studies')
export const createStudy = (form) => apiPost('/api/v1/studies', form)
export const updateStudy = (id, form) => apiPut(`/api/v1/studies/${id}`, form)
export const setStudyProgress = (id, currentAmount) =>
  apiPatch(`/api/v1/studies/${id}/progress`, { currentAmount })
export const deleteStudy = (id) => apiDelete(`/api/v1/studies/${id}`)

// 회사 지원 현황
export const fetchJobs = () => apiGet('/api/v1/job-applications')
export const createJob = (form) => apiPost('/api/v1/job-applications', form)
export const updateJob = (id, form) => apiPut(`/api/v1/job-applications/${id}`, form)
export const setJobStatus = (id, status) => apiPatch(`/api/v1/job-applications/${id}/status`, { status })
export const deleteJob = (id) => apiDelete(`/api/v1/job-applications/${id}`)

// ChatGPT 결과 붙여넣기 (target: TODO / STUDY / JOB_APPLICATION — 화면별 전용 프롬프트)
export const fetchImportPrompt = (target) => apiGet(`/api/v1/imports/prompt?target=${target}`)
export const previewImport = (target, rawText) => apiPost(`/api/v1/imports/preview?target=${target}`, { rawText })
export const applyImport = (target, rawText) => apiPost(`/api/v1/imports?target=${target}`, { rawText })
