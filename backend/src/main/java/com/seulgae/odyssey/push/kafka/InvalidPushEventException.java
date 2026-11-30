package com.seulgae.odyssey.push.kafka;

/**
 * 형식이 잘못된 푸시 요청 메시지. 다시 시도해도 처리할 수 없으므로 바로 DLT 로 보낸다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.kafka.PushKafkaConfig
 */
public class InvalidPushEventException extends RuntimeException {

    public InvalidPushEventException(String message) {
        super(message);
    }
}
