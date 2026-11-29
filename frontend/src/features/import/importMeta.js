import { JOB_STATUS } from '../job/jobMeta.js'
import { PRIORITY } from '../todo/todoMeta.js'

/** 붙여넣기 결과가 들어갈 테이블 */
export const IMPORT_TYPE = {
  TODO: { label: '해야 할 일', table: 'tb_odsy_todo' },
  DEVELOPMENT: { label: '개발 과제', table: 'tb_odsy_todo' },
  STUDY: { label: '학습 진도', table: 'tb_odsy_study' },
  JOB_APPLICATION: { label: '회사 지원 현황', table: 'tb_odsy_job_application' },
}

export const IMPORT_ACTION = {
  CREATE: { label: '신규', color: 'primary' },
  UPDATE: { label: '수정', color: 'warning' },
  UNCHANGED: { label: '변경 없음', color: 'default' },
  SKIPPED: { label: '제외', color: 'default' },
}

const FIELD_LABEL = {
  title: '제목',
  dueDate: '마감일',
  priority: '중요도',
  completed: '완료',
  memo: '메모',
  category: '분류',
  unit: '단위',
  totalAmount: '전체 분량',
  currentAmount: '현재 진도',
  progressPercent: '진행률',
  startDate: '시작일',
  targetDate: '목표일',
  companyName: '회사',
  positionTitle: '포지션',
  status: '단계',
  channel: '지원 경로',
  postingUrl: '공고 주소',
  appliedDate: '지원일',
  deadlineDate: '공고 마감일',
}

export const fieldLabel = (field) => FIELD_LABEL[field] ?? field

/** 코드 값을 사람이 읽는 값으로 */
export function fieldValue(field, value) {
  if (value === null || value === undefined) return '없음'
  if (field === 'priority') return PRIORITY[value]?.label ?? value
  if (field === 'status') return JOB_STATUS[value]?.label ?? value
  if (field === 'completed') return value === 'true' ? '완료' : '미완료'
  if (field === 'progressPercent') return `${value}%`
  return value
}
