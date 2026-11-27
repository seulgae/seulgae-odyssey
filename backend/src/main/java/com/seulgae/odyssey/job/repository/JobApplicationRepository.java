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

    /**
     * 회원의 지원 현황 중 주어진 공고들과 연결된 것. (공고 목록의 체크 표시)
     *
     * @param memberId (Long) 회원 ID
     * @param jobPostingIds (java.util.Collection&lt;Long&gt;) 공고 ID 목록
     * @return 연결된 지원 현황
     */
    List<JobApplication> findByMemberIdAndJobPostingIdIn(Long memberId, java.util.Collection<Long> jobPostingIds);

    /**
     * 회원의 지원 현황 중 공고와 연결된 것.
     *
     * @param memberId (Long) 회원 ID
     * @param jobPostingId (Long) 공고 ID
     * @return 연결된 지원 현황 (없으면 empty)
     */
    Optional<JobApplication> findByMemberIdAndJobPostingId(Long memberId, Long jobPostingId);

    /**
     * 회원의 지원 현황 중 공고와 연결되지 않은 것. (같은 링크로 직접 넣은 행을 찾을 때)
     *
     * @param memberId (Long) 회원 ID
     * @return 연결 안 된 지원 현황
     */
    List<JobApplication> findByMemberIdAndJobPostingIdIsNull(Long memberId);

    /**
     * 공고와의 연결을 모두 끊는다. (공고 삭제 직전, 지원 기록은 남긴다)
     *
     * @param jobPostingId (Long) 공고 ID
     * @return 바뀐 행 수
     */
    @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true, clearAutomatically = true)
    @org.springframework.data.jpa.repository.Query(
            "update JobApplication a set a.jobPostingId = null where a.jobPostingId = :jobPostingId")
    int unlinkPosting(Long jobPostingId);
}
