package com.seulgae.odyssey.study.entity;

/**
 * 진도에서 계산되는 학습 상태 (DB 컬럼 아님).
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see Study#status()
 */
public enum StudyStatus {
    NOT_STARTED, IN_PROGRESS, COMPLETED
}
