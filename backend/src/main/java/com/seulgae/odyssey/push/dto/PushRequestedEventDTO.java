package com.seulgae.odyssey.push.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Kafka 로 보내는 "모바일 푸시 요청" 이벤트. 처리에 필요한 최소 정보만 담는다.
 * FCM 토큰·알림 제목·내용 같은 개인정보는 넣지 않는다. (소비자가 DB 에서 조회)
 *
 * @param eventId (UUID) 이벤트 ID (중복 소비 추적용)
 * @param eventVersion (int) 형식 버전 (현재 1)
 * @param eventType (String) "NOTIFICATION_PUSH_REQUESTED"
 * @param notificationId (Long) 알림 ID
 * @param memberId (Long) 회원 ID
 * @param notificationType (String) 알림 종류
 * @param occurredAt (OffsetDateTime) 알림이 만들어진 시각
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.entity.OutboxEvent
 */
public record PushRequestedEventDTO(UUID eventId, int eventVersion, String eventType, Long notificationId,
                                    Long memberId, String notificationType, OffsetDateTime occurredAt) {

    /** 이벤트 종류 */
    public static final String EVENT_TYPE = "NOTIFICATION_PUSH_REQUESTED";
    /** 현재 형식 버전 */
    public static final int VERSION = 1;

    /**
     * 처리할 수 있는 형식인지 확인한다.
     *
     * @return 필수 값이 있고 버전·종류가 맞으면 true
     */
    public boolean valid() {
        return eventId != null && eventVersion == VERSION && EVENT_TYPE.equals(eventType)
                && notificationId != null && memberId != null;
    }
}
