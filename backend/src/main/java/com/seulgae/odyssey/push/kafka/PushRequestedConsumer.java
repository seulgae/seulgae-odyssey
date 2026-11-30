package com.seulgae.odyssey.push.kafka;

import com.seulgae.odyssey.push.dto.PushRequestedEventDTO;
import com.seulgae.odyssey.push.service.PushDispatchService;
import com.seulgae.odyssey.push.service.PushDispatchService.DispatchOutcome;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * 푸시 요청 소비자. 메시지를 검사하고 기기별 발송 서비스에 넘긴다.
 *
 * <p>Kafka 는 최소 한 번(at-least-once) 전달하므로 같은 메시지가 다시 올 수 있다.
 * 발송 서비스가 기기별 발송 기록으로 이미 보낸 기기를 건너뛰어 중복 발송을 막는다.
 * 처리가 끝나야(예외 없이 반환) 오프셋이 커밋된다.</p>
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.service.PushDispatchService
 */
public class PushRequestedConsumer {

    private final JsonMapper json = JsonMapper.builder().build();
    private final PushDispatchService dispatchService;

    public PushRequestedConsumer(PushDispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    /**
     * 푸시 요청 하나를 처리한다.
     *
     * @param record (ConsumerRecord&lt;String, String&gt;) Kafka 메시지 (키 = 회원 ID, 값 = 이벤트 JSON)
     * @exception InvalidPushEventException 형식이 잘못됐을 때 (재시도 없이 DLT)
     * @exception PushRetryException 일시 오류로 일부 기기에 보내지 못했을 때 (재시도)
     */
    @KafkaListener(topics = PushKafkaConfig.TOPIC_REQUESTED, groupId = PushKafkaConfig.GROUP_ID)
    public void onMessage(ConsumerRecord<String, String> record) {
        PushRequestedEventDTO event;
        try {
            event = json.readValue(record.value(), PushRequestedEventDTO.class);
        } catch (JacksonException e) {
            throw new InvalidPushEventException("JSON 형식이 아닌 푸시 요청");
        }
        if (event == null || !event.valid()) {
            throw new InvalidPushEventException("처리할 수 없는 푸시 요청 형식");
        }
        if (dispatchService.dispatch(event.notificationId()) == DispatchOutcome.RETRY) {
            throw new PushRetryException(event.notificationId());
        }
    }
}
