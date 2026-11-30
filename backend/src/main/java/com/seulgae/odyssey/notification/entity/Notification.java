package com.seulgae.odyssey.notification.entity;

import java.time.OffsetDateTime;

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
 * 알림 한 건. 웹 벨 목록의 원본이고, 모바일 푸시도 이 데이터를 기준으로 보낸다.
 * 같은 dedupKey 로는 회원당 한 번만 만들어진다. 푸시 수신은 읽음으로 치지 않는다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see "tb_odsy_notification"
 */
@Entity
@Table(name = "tb_odsy_notification")
public class Notification extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "notification_id")
    private Long id;

    @Column(name = "member_id", nullable = false, updatable = false)
    private Long memberId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30, updatable = false)
    private NotificationType type;

    @Column(name = "title", nullable = false, length = 100)
    private String title;

    @Column(name = "body", nullable = false, length = 500)
    private String body;

    @Column(name = "link_path", nullable = false, length = 200)
    private String linkPath;

    @Column(name = "dedup_key", nullable = false, length = 100, updatable = false)
    private String dedupKey;

    @Column(name = "read_at")
    private OffsetDateTime readAt;

    protected Notification() {
    }

    public Notification(Long memberId, NotificationType type, String dedupKey, String title, String body,
                        String linkPath) {
        this.memberId = memberId;
        this.type = type;
        this.dedupKey = dedupKey;
        this.title = title;
        this.body = body;
        this.linkPath = linkPath;
    }

    /**
     * 읽음으로 표시한다. (이미 읽었으면 그대로)
     *
     * @param now (OffsetDateTime) 읽은 시각
     */
    public void markRead(OffsetDateTime now) {
        if (readAt == null) {
            readAt = now;
        }
    }

    public Long getId() {
        return id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public NotificationType getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public String getLinkPath() {
        return linkPath;
    }

    public String getDedupKey() {
        return dedupKey;
    }

    public OffsetDateTime getReadAt() {
        return readAt;
    }
}
