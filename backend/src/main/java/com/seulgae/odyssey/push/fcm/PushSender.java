package com.seulgae.odyssey.push.fcm;

/**
 * 기기 한 대로 푸시를 보낸다. 운영은 FCM, 설정이 없으면 아무것도 보내지 않는 구현을 쓴다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.fcm.FcmPushSender
 */
public interface PushSender {

    /**
     * 보낼 수 있는 상태인지. (Firebase 인증 정보가 설정됐는지)
     *
     * @return 보낼 수 있으면 true
     */
    boolean available();

    /**
     * 기기 한 대로 보낸다. 예외를 던지지 않고 결과로 알려 준다.
     *
     * @param token (String) FCM 등록 토큰
     * @param message (PushMessage) 내용
     * @return 결과
     */
    PushSendResult send(String token, PushMessage message);
}
