package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

import com.seulgae.odyssey.push.dto.PushRequestedEventDTO;
import com.seulgae.odyssey.push.kafka.PushKafkaConfig;
import com.seulgae.odyssey.push.service.OutboxSender;
import com.seulgae.odyssey.push.service.PushDispatchService;
import com.seulgae.odyssey.push.service.PushDispatchService.DispatchOutcome;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.json.JsonMapper;

/**
 * Outbox 발행 → Kafka → 소비자 → 발송 서비스 흐름과 재시도·DLT 를 내장 Kafka(JVM 안, Docker 불필요)로 확인한다.
 * 실제 발송(FCM)·DB 처리는 가짜(Mockito)로 바꾼다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.kafka.PushRequestedConsumer
 */
@Tag("db")
@SpringBootTest(properties = {
        "odyssey.push.kafka.enabled=true",
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "odyssey.push.kafka.retry-initial-interval=PT0.2S"
})
@ActiveProfiles("local")
@EmbeddedKafka(partitions = 1, topics = {PushKafkaConfig.TOPIC_REQUESTED, PushKafkaConfig.TOPIC_DLT})
class PushKafkaFlowTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired
    private OutboxSender outboxSender;

    @Autowired
    private EmbeddedKafkaBroker broker;

    @MockitoBean
    private PushDispatchService dispatchService;

    @AfterEach
    void clear() {
        reset(dispatchService);
    }

    private static String event(long notificationId) {
        return JSON.writeValueAsString(new PushRequestedEventDTO(UUID.randomUUID(), 1,
                PushRequestedEventDTO.EVENT_TYPE, notificationId, 7L, "TEST", OffsetDateTime.now()));
    }

    // DLT 에서 marker 가 들어 있는 메시지를 찾는다 (다른 테스트의 DLT 메시지와 섞여도 되게)
    private ConsumerRecord<String, String> deadLetterContaining(String groupId, String marker) {
        Map<String, Object> props = KafkaTestUtils.consumerProps(broker, groupId, false);
        props.put("auto.offset.reset", "earliest");
        try (Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(),
                new StringDeserializer()).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(consumer, PushKafkaConfig.TOPIC_DLT);
            long deadline = System.currentTimeMillis() + 20_000;
            while (System.currentTimeMillis() < deadline) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
                    if (record.value().contains(marker)) {
                        return record;
                    }
                }
            }
            throw new AssertionError("DLT 에 메시지가 없음: " + marker);
        }
    }

    @Test
    void publishedEventIsConsumedAndDispatched() {
        when(dispatchService.dispatch(anyLong())).thenReturn(DispatchOutcome.COMPLETED);

        outboxSender.send("7", event(1001L));

        verify(dispatchService, timeout(15_000)).dispatch(1001L);
        verify(dispatchService, after(1_500).times(1)).dispatch(1001L);
    }

    @Test
    void retryableFailureRetriesThenGoesToDlt() {
        when(dispatchService.dispatch(2002L)).thenReturn(DispatchOutcome.RETRY);

        outboxSender.send("7", event(2002L));

        verify(dispatchService, timeout(20_000).times(1 + PushKafkaConfig.MAX_RETRIES)).dispatch(2002L);
        assertThat(deadLetterContaining("dlt-check-retry", "2002").value()).contains("2002");
    }

    @Test
    void malformedMessageGoesStraightToDlt() {
        outboxSender.send("7", "{\"eventType\":\"SOMETHING_ELSE\"}");

        ConsumerRecord<String, String> dead = deadLetterContaining("dlt-check-bad", "SOMETHING_ELSE");

        assertThat(dead.value()).contains("SOMETHING_ELSE");
        verify(dispatchService, after(1_000).never()).dispatch(anyLong());
    }
}
