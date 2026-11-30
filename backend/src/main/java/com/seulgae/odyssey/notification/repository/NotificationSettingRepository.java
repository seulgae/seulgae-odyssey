package com.seulgae.odyssey.notification.repository;

import com.seulgae.odyssey.notification.entity.NotificationSetting;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 회원별 알림 설정 (Spring Data JPA). ID = 회원 ID.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.entity.NotificationSetting
 */
public interface NotificationSettingRepository extends JpaRepository<NotificationSetting, Long> {
}
