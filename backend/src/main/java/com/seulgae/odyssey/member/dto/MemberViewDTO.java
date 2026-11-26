package com.seulgae.odyssey.member.dto;

import com.seulgae.odyssey.global.security.LoginMember;

/**
 * 로그인 회원 정보 응답. 비밀번호 해시는 절대 포함하지 않는다.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.global.security.LoginMember
 */
public record MemberViewDTO(Long memberId, String loginId, String nickname) {

    /**
     * 세션의 로그인 회원 정보를 응답 형식으로 바꾼다.
     *
     * @param loginMember (LoginMember) 로그인 회원
     * @return 회원 정보 응답
     */
    public static MemberViewDTO from(LoginMember loginMember) {
        return new MemberViewDTO(loginMember.memberId(), loginMember.loginId(), loginMember.nickname());
    }
}
