package com.seulgae.odyssey.member.service;

import com.seulgae.odyssey.member.dto.SignupRequestDTO;
import com.seulgae.odyssey.member.entity.Member;

/**
 * 회원가입 서비스.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.member.service.impl.AuthServiceImpl
 */
public interface AuthService {

    /**
     * 회원가입. 비밀번호는 해시로만 저장한다.
     *
     * @param request (SignupRequestDTO) 가입 정보
     * @return 저장된 회원
     * @exception com.seulgae.odyssey.global.error.ConflictException 아이디가 이미 있을 때
     */
    Member signup(SignupRequestDTO request);
}
