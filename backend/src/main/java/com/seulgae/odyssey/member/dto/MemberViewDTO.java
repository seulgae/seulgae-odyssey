package com.seulgae.odyssey.member.dto;

import com.seulgae.odyssey.global.security.LoginMember;

/** 로그인 회원 정보 응답 (비밀번호 해시는 절대 포함하지 않는다) */
public record MemberViewDTO(Long memberId, String loginId, String nickname) {

    public static MemberViewDTO from(LoginMember loginMember) {
        return new MemberViewDTO(loginMember.memberId(), loginMember.loginId(), loginMember.nickname());
    }
}
