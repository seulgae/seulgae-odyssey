package com.seulgae.odyssey.job.repository;

import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.job.entity.JobApplication;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/**
 * 지원 현황 조회·저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.job.entity.JobApplication
 */
public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    /**
     * 내용 수정·상태 변경·삭제를 직렬화하기 위해 회원의 지원 내역 한 건에 쓰기 잠금을 건다.
     *
     * @param id (Long) 지원 내역 ID
     * @param memberId (Long) 로그인 회원 ID
     * @return 지원 내역 (없으면 empty)
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<JobApplication> findByIdAndMemberId(Long id, Long memberId);

    /**
     * 회원의 지원 내역을 최근 지원일 순으로 조회한다. 지원일이 없는 항목은 마지막에 둔다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @return 지원 내역 목록
     */
    @Query("""
            select job from JobApplication job where job.memberId = :memberId
            order by job.appliedDate desc nulls last, job.updatedAt desc, job.id desc
            """)
    List<JobApplication> findByMemberIdOrderByAppliedDate(Long memberId);
}
