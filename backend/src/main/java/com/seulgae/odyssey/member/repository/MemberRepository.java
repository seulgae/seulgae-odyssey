package com.seulgae.odyssey.member.repository;

import java.util.Optional;

import com.seulgae.odyssey.member.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 회원 조회·저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.member.entity.Member
 */
public interface MemberRepository extends JpaRepository<Member, Long> {

    /**
     * 로그인 아이디로 회원을 찾는다.
     *
     * @param loginId (String) 로그인 아이디
     * @return 회원 (없으면 empty)
     */
    Optional<Member> findByLoginId(String loginId);

    /**
     * 로그인 아이디가 이미 쓰이고 있는지 확인한다.
     *
     * @param loginId (String) 로그인 아이디
     * @return 사용 중이면 true
     */
    boolean existsByLoginId(String loginId);
}
