package com.seulgae.odyssey.push.fcm;

/**
 * 기기 한 대로 보낸 결과. SENT 는 FCM 이 메시지를 받았다는 뜻이며, 기기에 표시됐다는 뜻은 아니다.
 *
 * @param outcome (Outcome) 결과 종류
 * @param messageId (String) FCM 메시지 ID (성공 시)
 * @param errorCode (String) 오류 코드 (실패 시)
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.fcm.PushSender
 */
public record PushSendResult(Outcome outcome, String messageId, String errorCode) {

    /** 결과 종류 */
    public enum Outcome {
        /** FCM 이 받음 */
        SENT,
        /** 토큰이 무효 (기기 해제·앱 삭제 등) → 기기 비활성화, 재시도 안 함 */
        INVALID_TOKEN,
        /** 일시적 장애 (네트워크·FCM 장애·요청 제한) → 재시도 */
        RETRYABLE,
        /** 영구 오류 (잘못된 메시지·인증 설정) → 재시도 안 함 */
        PERMANENT
    }

    /**
     * 성공 결과.
     *
     * @param messageId (String) FCM 메시지 ID
     * @return 결과
     */
    public static PushSendResult sent(String messageId) {
        return new PushSendResult(Outcome.SENT, messageId, null);
    }

    /**
     * 실패 결과.
     *
     * @param outcome (Outcome) 실패 종류
     * @param errorCode (String) 오류 코드
     * @return 결과
     */
    public static PushSendResult of(Outcome outcome, String errorCode) {
        return new PushSendResult(outcome, null, errorCode);
    }
}
