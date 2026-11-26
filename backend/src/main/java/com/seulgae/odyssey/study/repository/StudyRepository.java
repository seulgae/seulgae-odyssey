package com.seulgae.odyssey.study.repository;

import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.study.entity.Study;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 학습 항목 조회·저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.study.entity.Study
 */
public interface StudyRepository extends JpaRepository<Study, Long> {

    /**
     * 회원의 학습 하나를 찾는다. 다른 회원의 것이면 찾지 못한다.
     *
     * @param id (Long) 학습 ID
     * @param memberId (Long) 로그인 회원 ID
     * @return 학습 (없으면 empty)
     */
    Optional<Study> findByIdAndMemberId(Long id, Long memberId);

    /**
     * 회원의 학습 목록을 최근 수정 순으로 찾는다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @return 학습 목록
     */
    List<Study> findByMemberIdOrderByUpdatedAtDesc(Long memberId);
}
