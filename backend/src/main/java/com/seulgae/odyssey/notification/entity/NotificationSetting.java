package com.seulgae.odyssey.notification.entity;

import java.time.LocalTime;

import com.seulgae.odyssey.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 회원별 알림 설정. 행이 없으면 기본값(푸시 켬, 아침 요약 켬, 08:00)으로 본다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see "tb_odsy_notification_setting"
 */
@Entity
@Table(name = "tb_odsy_notification_setting")
public class NotificationSetting extends BaseTimeEntity {

    /** 기본 아침 요약 시각 */
    public static final LocalTime DEFAULT_SUMMARY_TIME = LocalTime.of(8, 0);

    @Id
    @Column(name = "member_id")
    private Long memberId;

    @Column(name = "push_enabled", nullable = false)
    private boolean pushEnabled = true;

    @Column(name = "daily_summary_enabled", nullable = false)
    private boolean dailySummaryEnabled = true;

    @Column(name = "daily_summary_time", nullable = false)
    private LocalTime dailySummaryTime = DEFAULT_SUMMARY_TIME;

    protected NotificationSetting() {
    }

    public NotificationSetting(Long memberId) {
        this.memberId = memberId;
    }

    /**
     * 설정을 바꾼다.
     *
     * @param pushEnabled (boolean) 모바일 푸시 받기
     * @param dailySummaryEnabled (boolean) 아침 요약 받기
     * @param dailySummaryTime (LocalTime) 아침 요약 시각 (초는 버림)
     */
    public void change(boolean pushEnabled, boolean dailySummaryEnabled, LocalTime dailySummaryTime) {
        this.pushEnabled = pushEnabled;
        this.dailySummaryEnabled = dailySummaryEnabled;
        this.dailySummaryTime = dailySummaryTime.withSecond(0).withNano(0);
    }

    public Long getMemberId() {
        return memberId;
    }

    public boolean isPushEnabled() {
        return pushEnabled;
    }

    public boolean isDailySummaryEnabled() {
        return dailySummaryEnabled;
    }

    public LocalTime getDailySummaryTime() {
        return dailySummaryTime;
    }
}
