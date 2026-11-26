package com.seulgae.odyssey.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 회원가입 요청. 아이디·비밀번호·닉네임 형식을 검증한다.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.member.service.AuthService
 */
public record SignupRequestDTO(
        @NotBlank(message = "아이디를 입력해 주세요.")
        @Pattern(regexp = "^[a-z0-9_]{4,30}$", message = "아이디는 영문 소문자·숫자·밑줄 4~30자입니다.")
        String loginId,

        @NotBlank(message = "비밀번호를 입력해 주세요.")
        @Size(min = 8, max = 64, message = "비밀번호는 8~64자입니다.")
        String password,

        @NotBlank(message = "닉네임을 입력해 주세요.")
        @Size(max = 30, message = "닉네임은 30자 이하입니다.")
        String nickname) {
}
