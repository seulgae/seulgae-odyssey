package com.seulgae.odyssey.notification.dto;

import java.util.List;

/**
 * 내 알림 목록 한 페이지와 안 읽은 수.
 *
 * @param items (List&lt;NotificationViewDTO&gt;) 알림 (최신순)
 * @param unreadCount (long) 안 읽은 알림 수 (전체)
 * @param page (int) 현재 페이지 (0부터)
 * @param totalPages (int) 전체 페이지 수
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.service.NotificationService
 */
public record NotificationPageDTO(List<NotificationViewDTO> items, long unreadCount, int page, int totalPages) {
}
