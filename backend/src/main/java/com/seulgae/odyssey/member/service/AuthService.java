package com.seulgae.odyssey.member.service;

import com.seulgae.odyssey.member.dto.SignupRequestDTO;
import com.seulgae.odyssey.member.entity.Member;

public interface AuthService {

    /** 회원가입. 아이디가 이미 있으면 ConflictException */
    Member signup(SignupRequestDTO request);
}
