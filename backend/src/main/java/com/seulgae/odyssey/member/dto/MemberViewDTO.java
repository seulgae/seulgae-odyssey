package com.seulgae.odyssey.member.dto;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.global.security.LoginMember.LoginType;

/**
 * 로그인 회원 정보 응답. 비밀번호 해시와 카카오 회원번호는 절대 포함하지 않는다.
 * 카카오 회원은 loginId 가 null 이고 loginType 이 KAKAO 다.
 *
 * @author seulgae
 * @version 1.1, 카카오 로그인 회원 추가
 * @see com.seulgae.odyssey.global.security.LoginMember
 */
public record MemberViewDTO(Long memberId, String loginId, String nickname, LoginType loginType) {

    /**
     * 세션의 로그인 회원 정보를 응답 형식으로 바꾼다.
     *
     * @param loginMember (LoginMember) 로그인 회원
     * @return 회원 정보 응답
     */
    public static MemberViewDTO from(LoginMember loginMember) {
        return new MemberViewDTO(loginMember.memberId(), loginMember.loginId(), loginMember.nickname(),
                loginMember.loginType());
    }
}
