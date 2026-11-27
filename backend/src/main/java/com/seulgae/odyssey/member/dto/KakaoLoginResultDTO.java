package com.seulgae.odyssey.member.dto;

import com.seulgae.odyssey.global.security.LoginMember;

/**
 * 카카오 로그인 결과. signedUp 이 true 면 이번 로그인에서 회원이 새로 만들어졌다.
 *
 * @author seulgae
 * @version 1.0, 카카오 로그인
 * @see com.seulgae.odyssey.member.service.KakaoLoginService
 */
public record KakaoLoginResultDTO(LoginMember member, boolean signedUp) {
}
