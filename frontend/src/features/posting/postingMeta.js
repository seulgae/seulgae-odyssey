/**
 * 채용 공고 화면 공통 값과 필터 ↔ URL 변환
 * @author seulgae
 * @version 1.0, 채용 공고
 */

export const CAREER_LEVEL = {
  NEW: '신입',
  JUNIOR: '1~3년',
  MID: '3~5년',
  SENIOR: '5년 이상',
  ANY: '경력 무관',
}

export const COMPANY_TYPE = {
  LARGE: '대기업',
  MIDSIZE: '중견',
  SMALL: '중소',
  STARTUP: '스타트업',
  PUBLIC: '공기업',
  FOREIGN: '외국계',
}

export const RATING_OPTIONS = ['', '2.0', '2.5', '3.0', '3.5', '4.0', '4.5']
export const EMPLOYEE_OPTIONS = ['', '10', '50', '100', '300', '1000']

export const POSTING_SORT = [
  { value: 'deadline', label: '마감 임박순' },
  { value: 'latest', label: '최신 등록순' },
  { value: 'rating', label: '평점 높은순' },
]

export const EMPTY_FILTER = {
  keywords: [],
  careerLevels: [],
  minRating: null,
  minEmployees: null,
  companyTypes: [],
  regions: [],
  remoteOk: false,
  count: 10,
}

const LIST_KEYS = ['keywords', 'careerLevels', 'companyTypes', 'regions']

/**
 * URL 쿼리 → 목록 필터
 * @param {URLSearchParams} params 주소의 쿼리
 * @returns {object} 필터 (count 제외)
 */
export function paramsToFilter(params) {
  const filter = { ...EMPTY_FILTER }
  LIST_KEYS.forEach((key) => {
    filter[key] = params.getAll(key).filter(Boolean)
  })
  filter.minRating = params.get('minRating') || null
  filter.minEmployees = params.get('minEmployees') || null
  filter.remoteOk = params.get('remoteOk') === 'true'
  return filter
}

/**
 * 목록 필터 → URL 쿼리 항목 (빈 조건은 넣지 않는다)
 * @param {object} filter 필터
 * @returns {Array<[string, string]>} [이름, 값] 목록
 */
export function filterToEntries(filter) {
  const entries = []
  LIST_KEYS.forEach((key) => (filter[key] ?? []).forEach((value) => entries.push([key, String(value)])))
  if (filter.minRating) entries.push(['minRating', String(filter.minRating)])
  if (filter.minEmployees) entries.push(['minEmployees', String(filter.minEmployees)])
  if (filter.remoteOk) entries.push(['remoteOk', 'true'])
  return entries
}

/**
 * 적용된 조건 수 (필터 버튼 배지용)
 * @param {object} filter 필터
 * @returns {number} 조건 수
 */
export function activeFilterCount(filter) {
  return filterToEntries(filter).length
}

/**
 * 마감일 D-day 표시
 * @param {string|null} date YYYY-MM-DD
 * @returns {{label: string, color: string}} 표시 문구와 색
 */
export function deadlineLabel(date) {
  if (!date) return { label: '상시', color: 'default' }
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  const days = Math.round((new Date(`${date}T00:00:00`) - today) / 86400000)
  if (days < 0) return { label: '마감', color: 'default' }
  if (days === 0) return { label: 'D-day', color: 'error' }
  return { label: `D-${days}`, color: days <= 3 ? 'error' : days <= 7 ? 'warning' : 'default' }
}
