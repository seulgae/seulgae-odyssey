package com.seulgae.odyssey.member.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 로그인 요청.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.member.controller.AuthController
 */
public record LoginRequestDTO(
        @NotBlank(message = "아이디를 입력해 주세요.") String loginId,
        @NotBlank(message = "비밀번호를 입력해 주세요.") String password) {
}
