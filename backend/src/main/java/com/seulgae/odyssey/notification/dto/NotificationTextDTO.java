package com.seulgae.odyssey.notification.dto;

/**
 * 알림에 쓸 제목·내용·이동 경로.
 *
 * @param title (String) 제목
 * @param body (String) 내용
 * @param linkPath (String) 눌렀을 때 이동할 앱 내부 경로
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.dto.DailySummaryCountsDTO
 */
public record NotificationTextDTO(String title, String body, String linkPath) {
}
