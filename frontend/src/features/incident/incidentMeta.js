/** 장애 과제 표시용 이름 (서버 enum 과 같은 코드) */

/** 장애 유형 */
export const INCIDENT_TYPES = [
  { value: 'ANY', label: '아무거나 (AI가 고름)' },
  { value: 'SLOW_QUERY', label: '느린 목록 조회' },
  { value: 'N_PLUS_ONE', label: 'N+1 조회' },
  { value: 'SLOW_SEARCH', label: '느린 검색' },
  { value: 'LOST_UPDATE', label: '동시성 갱신 손실' },
  { value: 'ERROR_HANDLING', label: '예외·트랜잭션 처리 누락' },
  { value: 'DATA_MISMATCH', label: '조회 결과 정합성 오류' },
]

/** 난이도 */
export const INCIDENT_DIFFICULTIES = [
  { value: 'EASY', label: '쉬움', description: '원인 1곳 · 마감 3일' },
  { value: 'NORMAL', label: '보통', description: '원인 1곳, 증상과 다른 계층 · 마감 5일' },
  { value: 'HARD', label: '어려움', description: '원인 2곳 · 마감 7일' },
]

/** 처리 단계 (DONE 은 검증 통과로만) */
export const INCIDENT_STAGES = [
  { value: 'RECEIVED', label: '접수' },
  { value: 'REPRODUCED', label: '재현' },
  { value: 'ANALYZED', label: '원인 분석' },
  { value: 'FIXED', label: '조치' },
  { value: 'DONE', label: '완료' },
]

/** 장애 과제로 만든 개발 과제의 제목 앞머리 */
export const INCIDENT_TITLE_PREFIX = '[장애] '
