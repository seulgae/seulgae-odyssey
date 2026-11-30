package com.seulgae.odyssey.push.entity;

/**
 * Outbox 이벤트 상태.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.entity.OutboxEvent
 */
public enum OutboxStatus {
    /** 아직 Kafka 로 보내지 못함 (다음 시도 대기) */
    PENDING,
    /** Kafka 브로커가 받았다고 응답함 */
    PUBLISHED,
    /** 최대 재시도까지 실패함 (사람이 확인) */
    FAILED
}
