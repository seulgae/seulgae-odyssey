package com.seulgae.odyssey.notification.dto;

import java.time.OffsetDateTime;

import com.seulgae.odyssey.notification.entity.Notification;
import com.seulgae.odyssey.notification.entity.NotificationType;

/**
 * 벨 목록의 알림 한 건.
 *
 * @param id (Long) 알림 ID
 * @param type (NotificationType) 종류
 * @param title (String) 제목
 * @param body (String) 내용
 * @param linkPath (String) 이동 경로
 * @param read (boolean) 읽었는지
 * @param createdAt (OffsetDateTime) 만든 시각
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.dto.NotificationPageDTO
 */
public record NotificationViewDTO(Long id, NotificationType type, String title, String body, String linkPath,
                                  boolean read, OffsetDateTime createdAt) {

    /**
     * 엔티티를 응답으로 바꾼다.
     *
     * @param n (Notification) 알림
     * @return 응답
     */
    public static NotificationViewDTO from(Notification n) {
        return new NotificationViewDTO(n.getId(), n.getType(), n.getTitle(), n.getBody(), n.getLinkPath(),
                n.getReadAt() != null, n.getCreatedAt());
    }
}
