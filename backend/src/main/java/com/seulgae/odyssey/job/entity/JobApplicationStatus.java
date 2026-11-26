package com.seulgae.odyssey.job.entity;

/** tb_odsy_job_application.status (ck_odsy_job_application_status 와 값이 같아야 한다) */
public enum JobApplicationStatus {
    /** 관심 */
    INTERESTED,
    /** 지원 완료 */
    APPLIED,
    /** 서류 합격 */
    DOCUMENT_PASSED,
    /** 면접 진행 */
    INTERVIEW,
    /** 최종 합격 */
    OFFER,
    /** 불합격 */
    REJECTED
}
