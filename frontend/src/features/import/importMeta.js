import { PRIORITY } from '../todo/todoMeta.js'

/** 붙여넣기 결과가 들어갈 테이블 */
export const IMPORT_TYPE = {
  TODO: { label: '해야 할 일', table: 'tb_odsy_todo' },
}

export const IMPORT_ACTION = {
  CREATE: { label: '신규', color: 'primary' },
  UPDATE: { label: '수정', color: 'warning' },
  UNCHANGED: { label: '변경 없음', color: 'default' },
}

const FIELD_LABEL = {
  title: '제목',
  dueDate: '마감일',
  priority: '중요도',
  completed: '완료',
  memo: '메모',
}

export const fieldLabel = (field) => FIELD_LABEL[field] ?? field

/** 코드 값을 사람이 읽는 값으로 */
export function fieldValue(field, value) {
  if (value === null || value === undefined) return '없음'
  if (field === 'priority') return PRIORITY[value]?.label ?? value
  if (field === 'completed') return value === 'true' ? '완료' : '미완료'
  return value
}
