package com.seulgae.odyssey.job.repository;

import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.job.entity.JobApplication;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 지원 현황 조회·저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.job.entity.JobApplication
 */
public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    /**
     * 회원의 지원 내역 하나를 찾는다. 다른 회원의 것이면 찾지 못한다.
     *
     * @param id (Long) 지원 내역 ID
     * @param memberId (Long) 로그인 회원 ID
     * @return 지원 내역 (없으면 empty)
     */
    Optional<JobApplication> findByIdAndMemberId(Long id, Long memberId);

    /**
     * 회원의 지원 내역을 최근 수정 순으로 찾는다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @return 지원 내역 목록
     */
    List<JobApplication> findByMemberIdOrderByUpdatedAtDesc(Long memberId);
}
