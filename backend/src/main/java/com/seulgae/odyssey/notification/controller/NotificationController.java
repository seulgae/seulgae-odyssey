package com.seulgae.odyssey.notification.controller;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.notification.dto.NotificationPageDTO;
import com.seulgae.odyssey.notification.dto.NotificationSettingDTO;
import com.seulgae.odyssey.notification.dto.NotificationViewDTO;
import com.seulgae.odyssey.notification.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 알림 API (벨 목록·읽음·테스트 알림·설정). 모두 로그인이 필요하다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.service.NotificationService
 */
@RestController
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /**
     * 내 알림 목록.
     *
     * @param me (LoginMember) 로그인 회원
     * @param page (int) 페이지 (0부터)
     * @return 한 페이지와 안 읽은 수
     */
    @GetMapping("/api/v1/notifications")
    public NotificationPageDTO list(@AuthenticationPrincipal LoginMember me,
                                    @RequestParam(defaultValue = "0") int page) {
        return notificationService.list(me.memberId(), page);
    }

    /**
     * 알림 하나 읽음.
     *
     * @param me (LoginMember) 로그인 회원
     * @param notificationId (Long) 알림 ID
     */
    @PatchMapping("/api/v1/notifications/{notificationId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@AuthenticationPrincipal LoginMember me, @PathVariable Long notificationId) {
        notificationService.markRead(me.memberId(), notificationId);
    }

    /**
     * 내 알림 모두 읽음.
     *
     * @param me (LoginMember) 로그인 회원
     */
    @PatchMapping("/api/v1/notifications/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead(@AuthenticationPrincipal LoginMember me) {
        notificationService.markAllRead(me.memberId());
    }

    /**
     * 테스트 알림 (실제 알림과 같은 경로로 푸시된다).
     *
     * @param me (LoginMember) 로그인 회원
     * @return 만든 알림
     */
    @PostMapping("/api/v1/notifications/test")
    @ResponseStatus(HttpStatus.CREATED)
    public NotificationViewDTO sendTest(@AuthenticationPrincipal LoginMember me) {
        return notificationService.sendTest(me.memberId());
    }

    /**
     * 내 알림 설정.
     *
     * @param me (LoginMember) 로그인 회원
     * @return 설정
     */
    @GetMapping("/api/v1/notification-settings")
    public NotificationSettingDTO getSetting(@AuthenticationPrincipal LoginMember me) {
        return notificationService.getSetting(me.memberId());
    }

    /**
     * 알림 설정 저장.
     *
     * @param me (LoginMember) 로그인 회원
     * @param request (NotificationSettingDTO) 새 설정
     * @return 저장한 설정
     */
    @PutMapping("/api/v1/notification-settings")
    public NotificationSettingDTO updateSetting(@AuthenticationPrincipal LoginMember me,
                                                @Valid @RequestBody NotificationSettingDTO request) {
        return notificationService.updateSetting(me.memberId(), request);
    }
}
