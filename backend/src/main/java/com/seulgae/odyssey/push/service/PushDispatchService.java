package com.seulgae.odyssey.push.service;

/**
 * 알림 하나를 회원의 기기들로 보낸다. (Kafka 소비자가 호출)
 * 이미 보낸 기기는 건너뛰므로 같은 이벤트를 여러 번 받아도 기기마다 한 번만 보낸다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.service.impl.PushDispatchServiceImpl
 */
public interface PushDispatchService {

    /** 발송 처리 결과 */
    enum DispatchOutcome {
        /** 보낼 기기를 모두 처리함 (성공·무효 토큰·영구 오류 포함) */
        COMPLETED,
        /** 보낼 필요가 없음 (알림 없음·푸시 꺼짐·기기 없음·FCM 설정 없음) */
        SKIPPED,
        /** 일시 오류로 실패한 기기가 있음 → 다시 시도해야 함 */
        RETRY
    }

    /**
     * 알림을 보낸다.
     *
     * @param notificationId (long) 알림 ID
     * @return 처리 결과
     */
    DispatchOutcome dispatch(long notificationId);
}
