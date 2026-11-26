package com.seulgae.odyssey.global.security;

import java.util.Collection;
import java.util.List;

import com.seulgae.odyssey.member.entity.Member;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * 세션에 저장되는 로그인 회원 정보.
 * 컨트롤러에서는 @AuthenticationPrincipal LoginMember 로 꺼내 memberId 를 사용한다.
 * 세션 직렬화 대상이므로 엔티티 대신 필요한 값만 복사해 둔다.
 */
public record LoginMember(Long memberId, String loginId, String nickname, String passwordHash)
        implements UserDetails {

    public static LoginMember from(Member member) {
        return new LoginMember(member.getId(), member.getLoginId(), member.getNickname(), member.getPasswordHash());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_USER"));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return loginId;
    }

    /** 인증이 끝난 뒤에는 해시를 세션에 들고 다닐 필요가 없다. */
    public LoginMember withoutPassword() {
        return new LoginMember(memberId, loginId, nickname, null);
    }
}
