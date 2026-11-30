package com.seulgae.odyssey.push.fcm;

import com.google.firebase.messaging.MessagingErrorCode;
import com.seulgae.odyssey.push.fcm.PushSendResult.Outcome;

/**
 * FCM 오류 코드를 "재시도할지" 기준으로 나눈다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.fcm.FcmPushSender
 */
public final class FcmErrorClassifier {

    private FcmErrorClassifier() {
    }

    /**
     * 오류 코드를 분류한다.
     *
     * @param code (MessagingErrorCode) FCM 오류 코드 (네트워크 오류 등으로 없으면 null)
     * @return 무효 토큰 / 재시도 / 영구 오류
     */
    public static Outcome classify(MessagingErrorCode code) {
        if (code == null) {
            return Outcome.RETRYABLE;
        }
        return switch (code) {
            case UNREGISTERED, SENDER_ID_MISMATCH -> Outcome.INVALID_TOKEN;
            case UNAVAILABLE, INTERNAL, QUOTA_EXCEEDED -> Outcome.RETRYABLE;
            default -> Outcome.PERMANENT;
        };
    }
}
