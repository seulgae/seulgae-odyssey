package com.seulgae.odyssey.global.security;

import com.seulgae.odyssey.member.repository.MemberRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 로그인 시 login_id 로 회원을 찾는다. (Spring Security DaoAuthenticationProvider 가 호출) */
@Service
public class LoginMemberDetailsService implements UserDetailsService {

    private final MemberRepository memberRepository;

    public LoginMemberDetailsService(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String loginId) {
        return memberRepository.findByLoginId(loginId)
                .map(LoginMember::from)
                .orElseThrow(() -> new UsernameNotFoundException("회원 없음"));
    }
}
