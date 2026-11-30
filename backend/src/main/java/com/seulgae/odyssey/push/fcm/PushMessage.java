package com.seulgae.odyssey.push.fcm;

import java.time.OffsetDateTime;

/**
 * 기기로 보낼 푸시 내용. FCM 에는 data 메시지로만 보내고, 기기의 서비스 워커가 시스템 알림으로 표시한다.
 *
 * @param notificationId (Long) 알림 ID (기기에서 같은 알림을 한 번만 표시하는 tag 로 쓴다)
 * @param title (String) 제목
 * @param body (String) 내용
 * @param link (String) 눌렀을 때 이동할 앱 내부 경로
 * @param sentAt (OffsetDateTime) 알림 시각
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.fcm.PushSender
 */
public record PushMessage(Long notificationId, String title, String body, String link, OffsetDateTime sentAt) {
}
