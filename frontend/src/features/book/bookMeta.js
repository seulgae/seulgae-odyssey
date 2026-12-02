/**
 * 문제집 화면 공통 값
 * @author seulgae
 * @version 1.0, 문제집 서재
 */

export const BOOK_CATEGORY = {
  LEARNING: { label: '학습' },
  INTERVIEW: { label: '면접' },
}

export const BOOK_SCOPE = [
  { value: 'all', label: '전체' },
  { value: 'subscribed', label: '내 구독' },
  { value: 'mine', label: '내가 등록' },
]

export const BOOK_SORT = [
  { value: 'latest', label: '최신순' },
  { value: 'popular', label: '구독 많은 순' },
]

// 표지 색 (책 ID로 고른다 → 같은 책은 늘 같은 색)
const COVER_COLORS = [
  ['#2b6cb0', '#1f4e80'],
  ['#2f7f86', '#1d575c'],
  ['#7c2d12', '#431407'],
  ['#4c1d95', '#2e1065'],
  ['#065f46', '#022c22'],
  ['#9f1239', '#4c0519'],
  ['#334155', '#0f172a'],
  ['#a16207', '#713f12'],
]

/**
 * 책 표지 색.
 * @param {number} id 책 ID
 * @returns {[string, string]} [밝은 색, 어두운 색]
 */
export function coverColor(id) {
  return COVER_COLORS[Math.abs(Number(id) || 0) % COVER_COLORS.length]
}
