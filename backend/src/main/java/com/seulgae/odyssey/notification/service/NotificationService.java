package com.seulgae.odyssey.notification.service;

import java.util.Optional;

import com.seulgae.odyssey.notification.dto.NotificationPageDTO;
import com.seulgae.odyssey.notification.dto.NotificationSettingDTO;
import com.seulgae.odyssey.notification.dto.NotificationViewDTO;
import com.seulgae.odyssey.notification.entity.NotificationType;

/**
 * 알림 본체: 생성(+ 푸시 요청 Outbox), 벨 목록, 읽음, 설정.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.service.impl.NotificationServiceImpl
 */
public interface NotificationService {

    /** 목록 한 페이지의 알림 수 */
    int PAGE_SIZE = 20;

    /**
     * 알림을 만든다. 같은 회원·같은 dedupKey 가 이미 있으면 아무것도 하지 않는다.
     * 회원이 모바일 푸시를 켜 두었으면 같은 트랜잭션에서 푸시 요청 Outbox 이벤트도 저장한다.
     *
     * @param memberId (Long) 받을 회원 ID
     * @param type (NotificationType) 종류
     * @param dedupKey (String) 중복 방지 키
     * @param title (String) 제목
     * @param body (String) 내용
     * @param linkPath (String) 이동 경로 ("/" 로 시작하는 앱 내부 경로)
     * @return 만든 알림 (이미 있으면 empty)
     * @exception IllegalArgumentException 이동 경로가 앱 내부 경로가 아닐 때
     */
    Optional<NotificationViewDTO> create(Long memberId, NotificationType type, String dedupKey, String title,
                                         String body, String linkPath);

    /**
     * 내 알림 목록.
     *
     * @param memberId (Long) 회원 ID
     * @param page (int) 페이지 (0부터)
     * @return 한 페이지와 안 읽은 수
     */
    NotificationPageDTO list(Long memberId, int page);

    /**
     * 알림 하나를 읽음으로 바꾼다.
     *
     * @param memberId (Long) 회원 ID
     * @param notificationId (Long) 알림 ID
     * @exception com.seulgae.odyssey.global.error.NotFoundException 내 알림이 아닐 때
     */
    void markRead(Long memberId, Long notificationId);

    /**
     * 내 알림을 모두 읽음으로 바꾼다.
     *
     * @param memberId (Long) 회원 ID
     */
    void markAllRead(Long memberId);

    /**
     * 테스트 알림을 만든다. (실제 알림과 같은 경로로 푸시된다)
     *
     * @param memberId (Long) 회원 ID
     * @return 만든 알림
     */
    NotificationViewDTO sendTest(Long memberId);

    /**
     * 내 알림 설정. (저장한 적 없으면 기본값)
     *
     * @param memberId (Long) 회원 ID
     * @return 설정
     */
    NotificationSettingDTO getSetting(Long memberId);

    /**
     * 알림 설정을 저장한다.
     *
     * @param memberId (Long) 회원 ID
     * @param setting (NotificationSettingDTO) 새 설정
     * @return 저장한 설정
     */
    NotificationSettingDTO updateSetting(Long memberId, NotificationSettingDTO setting);
}
