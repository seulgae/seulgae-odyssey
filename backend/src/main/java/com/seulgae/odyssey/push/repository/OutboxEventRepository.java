package com.seulgae.odyssey.push.repository;

import java.time.OffsetDateTime;
import java.util.List;

import com.seulgae.odyssey.push.entity.OutboxEvent;
import com.seulgae.odyssey.push.entity.OutboxStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/**
 * Outbox 이벤트 조회·저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.entity.OutboxEvent
 */
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    /**
     * 지금 발행할 차례인 이벤트 (오래된 순).
     *
     * @param status (OutboxStatus) PENDING
     * @param now (OffsetDateTime) 기준 시각
     * @param pageable (Pageable) 한 번에 가져올 개수
     * @return 발행할 이벤트
     */
    @Query("""
            select e from OutboxEvent e
            where e.status = :status and e.nextRetryAt <= :now
            order by e.id
            """)
    List<OutboxEvent> findDue(OutboxStatus status, OffsetDateTime now, Pageable pageable);

    /**
     * 오래된 발행 완료 이벤트를 지운다. (보관 기간이 지난 것)
     *
     * @param before (OffsetDateTime) 이 시각보다 먼저 발행된 것
     * @return 지운 수
     */
    @Modifying
    @Query("delete from OutboxEvent e where e.status = com.seulgae.odyssey.push.entity.OutboxStatus.PUBLISHED "
            + "and e.publishedAt < :before")
    int deletePublishedBefore(OffsetDateTime before);
}
