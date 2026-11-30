package com.seulgae.odyssey.notification.repository;

import java.time.OffsetDateTime;
import java.util.Optional;

import com.seulgae.odyssey.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/**
 * 알림 조회·저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.entity.Notification
 */
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    /**
     * 내 알림 목록 (최신순).
     *
     * @param memberId (Long) 회원 ID
     * @param pageable (Pageable) 페이지
     * @return 알림 페이지
     */
    Page<Notification> findByMemberIdOrderByCreatedAtDescIdDesc(Long memberId, Pageable pageable);

    /**
     * 안 읽은 알림 수.
     *
     * @param memberId (Long) 회원 ID
     * @return 안 읽은 수
     */
    long countByMemberIdAndReadAtIsNull(Long memberId);

    /**
     * 내 알림 하나. 다른 회원의 것이면 찾지 못한다.
     *
     * @param id (Long) 알림 ID
     * @param memberId (Long) 회원 ID
     * @return 알림 (없으면 empty)
     */
    Optional<Notification> findByIdAndMemberId(Long id, Long memberId);

    /**
     * 같은 키의 알림이 이미 있는지 확인한다.
     *
     * @param memberId (Long) 회원 ID
     * @param dedupKey (String) 중복 방지 키
     * @return 있으면 true
     */
    boolean existsByMemberIdAndDedupKey(Long memberId, String dedupKey);

    /**
     * 내 안 읽은 알림을 모두 읽음으로 바꾼다.
     *
     * @param memberId (Long) 회원 ID
     * @param now (OffsetDateTime) 읽은 시각
     * @return 바뀐 수
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Notification n set n.readAt = :now where n.memberId = :memberId and n.readAt is null")
    int markAllRead(Long memberId, OffsetDateTime now);
}
