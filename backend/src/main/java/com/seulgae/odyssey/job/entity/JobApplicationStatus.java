package com.seulgae.odyssey.job.entity;

/**
 * 지원 진행 단계. DB 체크 제약(ck_odsy_job_application_status)과 값이 같아야 한다.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see "tb_odsy_job_application.status"
 */
public enum JobApplicationStatus {
    /** 관심 */
    INTERESTED,
    /** 지원 완료 */
    APPLIED,
    /** 서류 합격 */
    DOCUMENT_PASSED,
    /** 면접 진행 */
    INTERVIEW,
    /** 면접 불참 */
    INTERVIEW_NO_SHOW,
    /** 최종 합격 */
    OFFER,
    /** 불합격 */
    REJECTED
}
