package com.seulgae.odyssey.member.dto;

/**
 * 카카오 사용자 정보 (/v2/user/me) 중 오디세이가 쓰는 값. 닉네임은 동의하지 않았으면 null 이다.
 *
 * @author seulgae
 * @version 1.0, 카카오 로그인
 * @see com.seulgae.odyssey.member.client.KakaoClient
 */
public record KakaoUserDTO(long id, String nickname) {
}
