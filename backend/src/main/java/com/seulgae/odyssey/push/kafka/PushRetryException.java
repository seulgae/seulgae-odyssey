package com.seulgae.odyssey.push.kafka;

/**
 * 일시 오류로 일부 기기에 보내지 못함. 소비자 오류 처리기가 간격을 두고 다시 시도한다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.kafka.PushKafkaConfig
 */
public class PushRetryException extends RuntimeException {

    public PushRetryException(long notificationId) {
        super("알림 " + notificationId + " 푸시 일부 실패, 재시도");
    }
}
