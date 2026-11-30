package com.seulgae.odyssey.push.entity;

import java.time.OffsetDateTime;

import com.seulgae.odyssey.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 푸시 받을 기기 (FCM 등록 토큰). 토큰 하나는 한 회원에게만 속한다.
 * 다른 회원이 같은 기기에서 로그인해 등록하면 소유가 그 회원으로 옮겨진다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see "tb_odsy_push_device"
 */
@Entity
@Table(name = "tb_odsy_push_device")
public class PushDevice extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "push_device_id")
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "token", nullable = false, length = 512, updatable = false)
    private String token;

    @Column(name = "platform", length = 20)
    private String platform;

    @Column(name = "user_agent", length = 300)
    private String userAgent;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "last_seen_at", nullable = false)
    private OffsetDateTime lastSeenAt;

    protected PushDevice() {
    }

    public PushDevice(Long memberId, String token, String platform, String userAgent, OffsetDateTime now) {
        this.token = token;
        register(memberId, platform, userAgent, now);
    }

    /**
     * 이 기기를 회원에게 (다시) 등록한다. 다른 회원 소유였다면 옮겨진다.
     *
     * @param memberId (Long) 회원 ID
     * @param platform (String) 플랫폼 (android 등)
     * @param userAgent (String) 브라우저 정보 (300자로 자름)
     * @param now (OffsetDateTime) 등록 시각
     */
    public void register(Long memberId, String platform, String userAgent, OffsetDateTime now) {
        this.memberId = memberId;
        this.platform = platform;
        this.userAgent = userAgent == null ? null : userAgent.substring(0, Math.min(300, userAgent.length()));
        this.enabled = true;
        this.lastSeenAt = now;
    }

    /**
     * 푸시를 받지 않게 한다. (해제했거나 FCM 이 무효 토큰이라고 알려 줌)
     */
    public void disable() {
        this.enabled = false;
    }

    public Long getId() {
        return id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public String getToken() {
        return token;
    }

    public boolean isEnabled() {
        return enabled;
    }
}
