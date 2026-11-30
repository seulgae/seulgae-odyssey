package com.seulgae.odyssey.push.service;

/**
 * Outbox 이벤트를 메시지 브로커로 보낸다. 운영은 Kafka 구현을 쓴다.
 * 브로커가 받았다고 응답할 때까지 기다리고, 실패하면 예외를 던진다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.service.impl.OutboxPublisher
 */
public interface OutboxSender {

    /**
     * 이벤트 하나를 보낸다.
     *
     * @param key (String) 메시지 키 (회원 ID)
     * @param payload (String) JSON 본문
     * @exception RuntimeException 브로커가 받지 못했을 때
     */
    void send(String key, String payload);
}
