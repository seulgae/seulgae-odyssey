/** 지원 단계 (백엔드 JobApplicationStatus 와 같은 순서) */
export const JOB_STATUS = {
  INTERESTED: { label: '관심', color: 'default' },
  APPLIED: { label: '지원 완료', color: 'info' },
  DOCUMENT_PASSED: { label: '서류 합격', color: 'primary' },
  INTERVIEW: { label: '면접', color: 'warning' },
  INTERVIEW_NO_SHOW: { label: '면접 불참', color: 'error' },
  OFFER: { label: '최종 합격', color: 'success' },
  REJECTED: { label: '불합격', color: 'error' },
}

export const JOB_STATUS_KEYS = Object.keys(JOB_STATUS)
export const JOB_TIME_ZONE = 'Asia/Seoul'
