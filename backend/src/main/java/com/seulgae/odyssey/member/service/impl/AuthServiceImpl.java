package com.seulgae.odyssey.member.service.impl;

import com.seulgae.odyssey.global.error.ConflictException;
import com.seulgae.odyssey.member.dto.SignupRequestDTO;
import com.seulgae.odyssey.member.entity.Member;
import com.seulgae.odyssey.member.repository.MemberRepository;
import com.seulgae.odyssey.member.service.AuthService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthServiceImpl(MemberRepository memberRepository, PasswordEncoder passwordEncoder) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 비밀번호는 해시만 저장한다.
     * 아이디 중복은 먼저 조회로 막고, 동시 가입은 DB UNIQUE 제약(uk_odsy_member_login_id)이 최종 방어한다.
     */
    @Override
    @Transactional
    public Member signup(SignupRequestDTO request) {
        if (memberRepository.existsByLoginId(request.loginId())) {
            throw new ConflictException("이미 사용 중인 아이디입니다.");
        }
        Member member = new Member(request.loginId(), passwordEncoder.encode(request.password()),
                request.nickname().strip());
        return memberRepository.save(member);
    }
}
