package com.seulgae.odyssey.member.repository;

import java.util.Optional;

import com.seulgae.odyssey.member.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 회원 조회·저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.1, 카카오 로그인 회원 추가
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

    /**
     * 카카오 회원번호로 회원을 찾는다.
     *
     * @param kakaoId (Long) 카카오 회원번호
     * @return 카카오 회원 (처음 로그인이면 empty)
     */
    Optional<Member> findByKakaoId(Long kakaoId);
}
