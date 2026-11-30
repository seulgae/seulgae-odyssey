package com.seulgae.odyssey.push.kafka;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.seulgae.odyssey.push.service.OutboxSender;
import org.springframework.kafka.core.KafkaTemplate;

/**
 * Outbox 이벤트를 Kafka 로 보낸다. 브로커가 받았다고 응답할 때까지(최대 10초) 기다린다.
 * 응답이 없거나 실패하면 예외를 던져 Outbox 발행기가 나중에 다시 시도하게 한다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.service.impl.OutboxPublisher
 */
public class KafkaOutboxSender implements OutboxSender {

    private static final long TIMEOUT_SECONDS = 10;

    private final KafkaTemplate<String, String> template;
    private final String topic;

    public KafkaOutboxSender(KafkaTemplate<String, String> template, String topic) {
        this.template = template;
        this.topic = topic;
    }

    @Override
    public void send(String key, String payload) {
        try {
            template.send(topic, key, payload).get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Kafka 발행이 중단됐습니다.", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Kafka 발행에 실패했습니다.", e);
        }
    }
}
