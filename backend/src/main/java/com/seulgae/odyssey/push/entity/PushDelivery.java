package com.seulgae.odyssey.push.entity;

import com.seulgae.odyssey.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 알림 × 기기 발송 결과. 이미 SENT 인 기기에는 같은 알림을 다시 보내지 않는다. (중복 소비 대비)
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see "tb_odsy_push_delivery"
 */
@Entity
@Table(name = "tb_odsy_push_delivery")
public class PushDelivery extends BaseTimeEntity {

    /** 발송 결과 */
    public enum Status {
        /** FCM 이 받음 */
        SENT,
        /** 실패 (다음 소비 때 다시 시도될 수 있음) */
        FAILED,
        /** 무효 토큰 */
        INVALID
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "push_delivery_id")
    private Long id;

    @Column(name = "notification_id", nullable = false, updatable = false)
    private Long notificationId;

    @Column(name = "push_device_id", nullable = false, updatable = false)
    private Long pushDeviceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private Status status;

    @Column(name = "fcm_message_id", length = 200)
    private String fcmMessageId;

    @Column(name = "error_code", length = 100)
    private String errorCode;

    @Column(name = "attempts", nullable = false)
    private int attempts;

    protected PushDelivery() {
    }

    public PushDelivery(Long notificationId, Long pushDeviceId) {
        this.notificationId = notificationId;
        this.pushDeviceId = pushDeviceId;
        this.status = Status.FAILED;
    }

    /**
     * 발송 결과를 기록한다.
     *
     * @param status (Status) 결과
     * @param fcmMessageId (String) FCM 메시지 ID (성공 시)
     * @param errorCode (String) 오류 코드 (실패 시, 100자로 자름)
     */
    public void record(Status status, String fcmMessageId, String errorCode) {
        this.status = status;
        this.fcmMessageId = fcmMessageId;
        this.errorCode = errorCode == null ? null : errorCode.substring(0, Math.min(100, errorCode.length()));
        this.attempts++;
    }

    /**
     * 이미 보냈는지.
     *
     * @return SENT 면 true
     */
    public boolean isSent() {
        return status == Status.SENT;
    }

    public Status getStatus() {
        return status;
    }
}
