package com.seulgae.odyssey.push.kafka;

import java.time.OffsetDateTime;
import java.time.ZoneId;

import com.seulgae.odyssey.push.service.impl.OutboxPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * 5초마다 발행할 Outbox 이벤트를 Kafka 로 보내고, 1시간마다 오래된 발행 완료 이벤트를 지운다.
 * Kafka 가 켜졌을 때만 만들어진다. 서버가 꺼졌다 켜지면 쌓인 이벤트부터 다시 보낸다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.service.impl.OutboxPublisher
 */
public class OutboxPublishScheduler {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublishScheduler.class);
    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

    private final OutboxPublisher publisher;

    public OutboxPublishScheduler(OutboxPublisher publisher) {
        this.publisher = publisher;
    }

    /**
     * 발행할 차례인 이벤트를 보낸다.
     */
    @Scheduled(initialDelayString = "PT10S", fixedDelayString = "PT5S")
    public void publish() {
        try {
            publisher.publishDue(OffsetDateTime.now(KOREA));
        } catch (RuntimeException e) {
            log.warn("Outbox 발행 실패: {}", e.getClass().getSimpleName());
        }
    }

    /**
     * 보관 기간이 지난 발행 완료 이벤트를 지운다.
     */
    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT1H")
    public void cleanUp() {
        try {
            publisher.cleanUp(OffsetDateTime.now(KOREA));
        } catch (RuntimeException e) {
            log.warn("Outbox 정리 실패: {}", e.getClass().getSimpleName());
        }
    }
}
