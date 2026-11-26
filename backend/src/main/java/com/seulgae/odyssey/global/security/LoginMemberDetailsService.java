package com.seulgae.odyssey.global.security;

import com.seulgae.odyssey.member.repository.MemberRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 로그인 시 login_id 로 회원을 찾는다.
 * Spring Security DaoAuthenticationProvider 가 호출한다.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.global.config.SecurityConfig
 */
@Service
public class LoginMemberDetailsService implements UserDetailsService {

    private final MemberRepository memberRepository;

    public LoginMemberDetailsService(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    /**
     * login_id 로 회원을 찾는다.
     *
     * @param loginId (String) 로그인 아이디
     * @return 로그인 회원 정보
     * @exception UsernameNotFoundException 회원이 없을 때
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String loginId) {
        return memberRepository.findByLoginId(loginId)
                .map(LoginMember::from)
                .orElseThrow(() -> new UsernameNotFoundException("회원 없음"));
    }
}
