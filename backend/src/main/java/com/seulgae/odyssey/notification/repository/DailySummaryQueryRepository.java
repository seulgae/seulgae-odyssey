package com.seulgae.odyssey.notification.repository;

import java.time.LocalDate;
import java.util.List;

import com.seulgae.odyssey.job.entity.JobApplicationStatus;
import com.seulgae.odyssey.notification.dto.DailySummaryCountsDTO;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;

/**
 * 아침 요약에 쓸 숫자를 여러 도메인(할 일·지원 현황)에서 센다. 읽기 전용.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.dto.DailySummaryCountsDTO
 */
@Repository
public class DailySummaryQueryRepository {

    private static final int AHEAD_DAYS = 3;

    private final EntityManager em;

    public DailySummaryQueryRepository(EntityManager em) {
        this.em = em;
    }

    /**
     * 모든 회원 ID. (회원 수가 적어 한 번에 읽는다)
     *
     * @return 회원 ID 목록
     */
    public List<Long> allMemberIds() {
        return em.createQuery("select m.id from Member m order by m.id", Long.class).getResultList();
    }

    /**
     * 회원 한 명의 요약 숫자를 센다.
     *
     * @param memberId (Long) 회원 ID
     * @param today (LocalDate) 기준일
     * @return 요약 숫자
     */
    public DailySummaryCountsDTO count(Long memberId, LocalDate today) {
        long dueToday = em.createQuery("""
                        select count(t) from Todo t
                        where t.memberId = :m and t.completed = false and t.dueDate = :today
                        """, Long.class)
                .setParameter("m", memberId).setParameter("today", today).getSingleResult();
        long overdue = em.createQuery("""
                        select count(t) from Todo t
                        where t.memberId = :m and t.completed = false and t.dueDate < :today
                        """, Long.class)
                .setParameter("m", memberId).setParameter("today", today).getSingleResult();
        long assignments = em.createQuery("""
                        select count(t) from Todo t
                        where t.memberId = :m and t.completed = false and t.developmentAssignment = true
                          and t.dueDate > :today and t.dueDate <= :until
                        """, Long.class)
                .setParameter("m", memberId).setParameter("today", today)
                .setParameter("until", today.plusDays(AHEAD_DAYS)).getSingleResult();
        long jobs = em.createQuery("""
                        select count(j) from JobApplication j
                        where j.memberId = :m and j.status in :statuses
                          and j.deadlineDate >= :today and j.deadlineDate <= :until
                        """, Long.class)
                .setParameter("m", memberId)
                .setParameter("statuses", List.of(JobApplicationStatus.INTERESTED, JobApplicationStatus.APPLIED))
                .setParameter("today", today).setParameter("until", today.plusDays(AHEAD_DAYS)).getSingleResult();
        return new DailySummaryCountsDTO(dueToday, overdue, assignments, jobs);
    }
}
