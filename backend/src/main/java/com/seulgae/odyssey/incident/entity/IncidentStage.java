package com.seulgae.odyssey.incident.entity;

/**
 * 장애 처리 단계. 접수 → 재현 → 원인 분석 → 조치 → 완료. 완료는 검증 통과로만 된다.
 *
 * @author seulgae
 * @version 1.0, 장애 과제 (SM 유지보수 실습)
 * @see DevIncident
 */
public enum IncidentStage {
    /** 접수 */
    RECEIVED,
    /** 재현 */
    REPRODUCED,
    /** 원인 분석 */
    ANALYZED,
    /** 조치 */
    FIXED,
    /** 완료 (검증 통과) */
    DONE
}
