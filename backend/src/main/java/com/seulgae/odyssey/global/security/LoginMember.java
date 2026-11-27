package com.seulgae.odyssey.global.security;

import java.util.Collection;
import java.util.List;

import com.seulgae.odyssey.member.entity.Member;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * 세션에 저장되는 로그인 회원 정보.
 * 컨트롤러에서는 {@code @AuthenticationPrincipal LoginMember} 로 꺼내 memberId 를 사용한다.
 * 세션은 DB(tb_odsy_session)에 Java 직렬화로 저장되므로 엔티티 대신 필요한 값만 복사해 둔다.
 *
 * @author seulgae
 * @version 1.1, 카카오 로그인 회원 추가
 * @see LoginMemberDetailsService
 */
public record LoginMember(Long memberId, String loginId, String nickname, String passwordHash, LoginType loginType)
        implements UserDetails {

    /**
     * 로그인 수단. 화면이 "아이디 계정 / 카카오 계정" 을 구분해 보여줄 때 쓴다.
     */
    public enum LoginType {
        PASSWORD, KAKAO
    }

    /**
     * 회원 엔티티에서 세션용 값만 복사한다.
     *
     * @param member (Member) 회원 엔티티
     * @return 로그인 회원 정보
     */
    public static LoginMember from(Member member) {
        return new LoginMember(member.getId(), member.getLoginId(), member.getNickname(), member.getPasswordHash(),
                member.isKakaoMember() ? LoginType.KAKAO : LoginType.PASSWORD);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_USER"));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    /**
     * 세션 테이블의 principal_name 에 저장되는 이름. 카카오 회원은 아이디가 없으므로 "kakao:회원ID" 로 쓴다.
     *
     * @return 로그인 아이디 또는 "kakao:회원ID"
     */
    @Override
    public String getUsername() {
        return loginId != null ? loginId : "kakao:" + memberId;
    }

    /**
     * 인증이 끝난 뒤 비밀번호 해시를 뺀 사본을 만든다. (세션에 해시를 들고 다니지 않기 위해)
     *
     * @return 해시가 없는 로그인 회원 정보
     */
    public LoginMember withoutPassword() {
        return new LoginMember(memberId, loginId, nickname, null, loginType);
    }
}
