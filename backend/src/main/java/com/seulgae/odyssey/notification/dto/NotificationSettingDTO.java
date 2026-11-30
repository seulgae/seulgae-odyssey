package com.seulgae.odyssey.notification.dto;

import com.seulgae.odyssey.notification.entity.NotificationSetting;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * 알림 설정 (조회·저장 공통).
 *
 * @param pushEnabled (Boolean) 모바일 푸시 받기
 * @param dailySummaryEnabled (Boolean) 아침 요약 받기
 * @param dailySummaryTime (String) 아침 요약 시각 "HH:mm"
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.entity.NotificationSetting
 */
public record NotificationSettingDTO(
        @NotNull(message = "푸시 사용 여부가 필요합니다.") Boolean pushEnabled,
        @NotNull(message = "아침 요약 사용 여부가 필요합니다.") Boolean dailySummaryEnabled,
        @NotBlank(message = "아침 요약 시각이 필요합니다.")
        @Pattern(regexp = "([01]\\d|2[01]):[0-5]\\d",
                message = "아침 요약 시각은 00:00~21:59 사이여야 합니다. (22시 이후에는 보내지 않음)")
        String dailySummaryTime) {

    /**
     * 엔티티를 응답으로 바꾼다.
     *
     * @param s (NotificationSetting) 설정
     * @return 응답
     */
    public static NotificationSettingDTO from(NotificationSetting s) {
        return new NotificationSettingDTO(s.isPushEnabled(), s.isDailySummaryEnabled(),
                String.format("%02d:%02d", s.getDailySummaryTime().getHour(), s.getDailySummaryTime().getMinute()));
    }
}
