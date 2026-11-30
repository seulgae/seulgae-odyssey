package com.seulgae.odyssey.push.kafka;

import java.time.Duration;

import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

/**
 * 모바일 푸시의 Kafka 설정. odyssey.push.kafka.enabled=true 일 때만 켜진다.
 * (꺼져 있으면 Outbox 이벤트는 PENDING 으로 쌓이기만 하고, 알림 저장·조회는 그대로 동작한다)
 *
 * <ul>
 *   <li>발행: Outbox 발행기가 {@link KafkaOutboxSender}로 {@value #TOPIC_REQUESTED} 에 보낸다. 키 = 회원 ID</li>
 *   <li>소비: {@link PushRequestedConsumer} (그룹 {@value #GROUP_ID}) 가 받아 기기로 보낸다</li>
 *   <li>재시도: 일시 오류는 1초부터 2배씩 늘려 최대 {@value #MAX_RETRIES}번, 그래도 실패하면 {@value #TOPIC_DLT}</li>
 *   <li>형식이 잘못된 메시지는 재시도 없이 바로 {@value #TOPIC_DLT}</li>
 * </ul>
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.kafka.PushRequestedConsumer
 */
@Configuration
@ConditionalOnProperty(name = "odyssey.push.kafka.enabled", havingValue = "true")
public class PushKafkaConfig {

    /** 푸시 요청 토픽 */
    public static final String TOPIC_REQUESTED = "notification.push.requested";
    /** 처리하지 못한 메시지를 모아 두는 토픽 (Dead Letter Topic) */
    public static final String TOPIC_DLT = "notification.push.dlt";
    /** 소비자 그룹 */
    public static final String GROUP_ID = "odyssey-push";
    /** 소비자 재시도 횟수 (처음 시도 제외) */
    public static final int MAX_RETRIES = 3;

    /**
     * Outbox 이벤트를 Kafka 로 보내는 구현.
     *
     * @param template (KafkaTemplate&lt;String, String&gt;) Kafka 발행 도구
     * @return 발행기
     */
    @Bean
    public KafkaOutboxSender kafkaOutboxSender(KafkaTemplate<String, String> template) {
        return new KafkaOutboxSender(template, TOPIC_REQUESTED);
    }

    /**
     * 소비자 오류 처리: 제한된 재시도 + DLT.
     *
     * @param template (KafkaTemplate&lt;String, String&gt;) DLT 로 보낼 때 쓴다
     * @param initialInterval (Duration) 첫 재시도 간격 (기본 1초, 테스트에서 줄인다)
     * @return 오류 처리기
     */
    @Bean
    public DefaultErrorHandler pushErrorHandler(KafkaTemplate<String, String> template,
                                                @Value("${odyssey.push.kafka.retry-initial-interval:PT1S}")
                                                Duration initialInterval) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(template,
                (record, ex) -> new TopicPartition(TOPIC_DLT, -1));
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(MAX_RETRIES);
        backOff.setInitialInterval(initialInterval.toMillis());
        backOff.setMultiplier(2.0);
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, backOff);
        handler.addNotRetryableExceptions(InvalidPushEventException.class);
        return handler;
    }

    /**
     * 푸시 요청 소비자.
     *
     * @param dispatchService (com.seulgae.odyssey.push.service.PushDispatchService) 기기별 발송
     * @return 소비자
     */
    @Bean
    public PushRequestedConsumer pushRequestedConsumer(
            com.seulgae.odyssey.push.service.PushDispatchService dispatchService) {
        return new PushRequestedConsumer(dispatchService);
    }

    /**
     * Outbox 발행 주기 작업.
     *
     * @param publisher (com.seulgae.odyssey.push.service.impl.OutboxPublisher) 발행기
     * @return 주기 작업
     */
    @Bean
    public OutboxPublishScheduler outboxPublishScheduler(
            com.seulgae.odyssey.push.service.impl.OutboxPublisher publisher) {
        return new OutboxPublishScheduler(publisher);
    }
}
