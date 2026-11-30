package com.seulgae.odyssey.push.entity;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.seulgae.odyssey.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.ColumnTransformer;

/**
 * Transactional Outbox 이벤트. 알림을 저장하는 트랜잭션에서 함께 저장하고,
 * 발행기가 Kafka 로 보낸 뒤 브로커가 받았다고 응답하면 PUBLISHED 로 바꾼다.
 * 실패하면 30초 × 2^n (최대 1시간) 뒤 다시 시도하고, 10번 실패하면 FAILED 로 둔다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see "tb_odsy_outbox_event"
 */
@Entity
@Table(name = "tb_odsy_outbox_event")
public class OutboxEvent extends BaseTimeEntity {

    /** 최대 발행 시도 횟수 */
    public static final int MAX_RETRIES = 10;
    private static final Duration BASE_BACKOFF = Duration.ofSeconds(30);
    private static final Duration MAX_BACKOFF = Duration.ofHours(1);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "outbox_event_id")
    private Long id;

    @Column(name = "event_id", nullable = false, updatable = false)
    private UUID eventId;

    @Column(name = "aggregate_type", nullable = false, length = 50, updatable = false)
    private String aggregateType;

    @Column(name = "aggregate_id", nullable = false, updatable = false)
    private Long aggregateId;

    @Column(name = "event_type", nullable = false, length = 50, updatable = false)
    private String eventType;

    @Column(name = "message_key", nullable = false, length = 100, updatable = false)
    private String messageKey;

    @ColumnTransformer(write = "?::jsonb")
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb", updatable = false)
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OutboxStatus status = OutboxStatus.PENDING;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "next_retry_at", nullable = false)
    private OffsetDateTime nextRetryAt;

    @Column(name = "last_error", length = 500)
    private String lastError;

    @Column(name = "published_at")
    private OffsetDateTime publishedAt;

    protected OutboxEvent() {
    }

    public OutboxEvent(UUID eventId, String aggregateType, Long aggregateId, String eventType, String messageKey,
                       String payload, OffsetDateTime now) {
        this.eventId = eventId;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.messageKey = messageKey;
        this.payload = payload;
        this.nextRetryAt = now;
    }

    /**
     * 브로커가 받았다고 응답한 뒤 호출한다.
     *
     * @param now (OffsetDateTime) 발행 시각
     */
    public void markPublished(OffsetDateTime now) {
        this.status = OutboxStatus.PUBLISHED;
        this.publishedAt = now;
        this.lastError = null;
    }

    /**
     * 발행 실패를 기록하고 다음 시도 시각을 정한다. 최대 횟수에 닿으면 FAILED.
     *
     * @param error (String) 오류 요약 (500자로 자름, 비밀값을 넣지 않는다)
     * @param now (OffsetDateTime) 실패 시각
     */
    public void markFailed(String error, OffsetDateTime now) {
        this.retryCount++;
        this.lastError = error == null ? null : error.substring(0, Math.min(500, error.length()));
        if (retryCount >= MAX_RETRIES) {
            this.status = OutboxStatus.FAILED;
            return;
        }
        this.nextRetryAt = now.plus(backoff(retryCount));
    }

    /**
     * n번째 실패 뒤 기다릴 시간. 30초 × 2^(n-1), 최대 1시간.
     *
     * @param failures (int) 지금까지 실패 횟수 (1부터)
     * @return 기다릴 시간
     */
    public static Duration backoff(int failures) {
        int shift = Math.max(0, Math.min(failures - 1, 20));
        Duration wait = BASE_BACKOFF.multipliedBy(1L << shift);
        return wait.compareTo(MAX_BACKOFF) > 0 ? MAX_BACKOFF : wait;
    }

    public Long getId() {
        return id;
    }

    public UUID getEventId() {
        return eventId;
    }

    public String getEventType() {
        return eventType;
    }

    public Long getAggregateId() {
        return aggregateId;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public String getPayload() {
        return payload;
    }

    public OutboxStatus getStatus() {
        return status;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public OffsetDateTime getNextRetryAt() {
        return nextRetryAt;
    }

    public String getLastError() {
        return lastError;
    }
}
