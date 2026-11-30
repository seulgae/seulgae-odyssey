package com.seulgae.odyssey.push.repository;

import java.util.Optional;

import com.seulgae.odyssey.push.entity.PushDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 기기별 발송 결과 조회·저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.entity.PushDelivery
 */
public interface PushDeliveryRepository extends JpaRepository<PushDelivery, Long> {

    /**
     * 알림 하나 × 기기 하나의 결과.
     *
     * @param notificationId (Long) 알림 ID
     * @param pushDeviceId (Long) 기기 ID
     * @return 결과 (아직 보낸 적 없으면 empty)
     */
    Optional<PushDelivery> findByNotificationIdAndPushDeviceId(Long notificationId, Long pushDeviceId);
}
