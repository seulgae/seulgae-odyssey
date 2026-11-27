package com.seulgae.odyssey.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.Optional;

import com.seulgae.odyssey.global.security.LoginMember.LoginType;
import com.seulgae.odyssey.member.client.KakaoClient;
import com.seulgae.odyssey.member.client.KakaoProperties;
import com.seulgae.odyssey.member.dto.KakaoLoginResultDTO;
import com.seulgae.odyssey.member.dto.KakaoUserDTO;
import com.seulgae.odyssey.member.entity.Member;
import com.seulgae.odyssey.member.repository.MemberRepository;
import com.seulgae.odyssey.member.service.impl.KakaoLoginServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * 카카오 로그인 규칙 검증 (외부 호출·DB 없이 실행).
 * 첫 로그인 자동 가입, 재로그인, 닉네임 정리, 동시 가입 충돌을 확인한다.
 *
 * @author seulgae
 * @version 1.0, 카카오 로그인
 * @see com.seulgae.odyssey.member.service.impl.KakaoLoginServiceImpl
 */
class KakaoLoginServiceTest {

    private final KakaoClient kakaoClient = mock(KakaoClient.class);
    private final MemberRepository memberRepository = mock(MemberRepository.class);
    private final KakaoLoginServiceImpl service = new KakaoLoginServiceImpl(
            new KakaoProperties("rest-key", "", "http://localhost:5173/api/v1/auth/kakao/callback"),
            kakaoClient, memberRepository);

    @Test
    void enabledOnlyWithClientIdAndHttpRedirectUri() {
        assertThat(new KakaoProperties("rest-key", null, "https://example.com/cb").enabled()).isTrue();
        assertThat(new KakaoProperties("", null, "https://example.com/cb").enabled()).isFalse();
        assertThat(new KakaoProperties("rest-key", null, " ").enabled()).isFalse();
        assertThat(new KakaoProperties(null, null, null).enabled()).isFalse();
    }

    @Test
    void firstLoginSignsUpWithKakaoNickname() {
        given(kakaoClient.fetchUser("code")).willReturn(new KakaoUserDTO(1001L, "  슬개   항해사 "));
        given(memberRepository.findByKakaoId(1001L)).willReturn(Optional.empty());
        given(memberRepository.save(any(Member.class))).willAnswer(invocation -> invocation.getArgument(0));

        KakaoLoginResultDTO result = service.login("code");

        assertThat(result.signedUp()).isTrue();
        assertThat(result.member().nickname()).isEqualTo("슬개 항해사");
        assertThat(result.member().loginId()).isNull();
        assertThat(result.member().loginType()).isEqualTo(LoginType.KAKAO);
    }

    @Test
    void secondLoginUsesExistingMember() {
        Member existing = Member.ofKakao(1001L, "기존 닉네임");
        given(kakaoClient.fetchUser("code")).willReturn(new KakaoUserDTO(1001L, "바뀐 카카오 닉네임"));
        given(memberRepository.findByKakaoId(1001L)).willReturn(Optional.of(existing));

        KakaoLoginResultDTO result = service.login("code");

        assertThat(result.signedUp()).isFalse();
        assertThat(result.member().nickname()).isEqualTo("기존 닉네임"); // 오디세이 닉네임은 덮어쓰지 않는다
        verify(memberRepository, never()).save(any());
    }

    @Test
    void concurrentSignupFallsBackToSavedMember() {
        Member saved = Member.ofKakao(1001L, "먼저 저장된 회원");
        given(kakaoClient.fetchUser("code")).willReturn(new KakaoUserDTO(1001L, "슬개"));
        given(memberRepository.findByKakaoId(1001L)).willReturn(Optional.empty(), Optional.of(saved));
        given(memberRepository.save(any(Member.class))).willThrow(new DataIntegrityViolationException("uk_odsy_member_kakao_id"));

        KakaoLoginResultDTO result = service.login("code");

        assertThat(result.signedUp()).isFalse();
        assertThat(result.member().nickname()).isEqualTo("먼저 저장된 회원");
    }

    @Test
    void nicknameIsDefaultedAndCutToThirtyCharacters() {
        given(kakaoClient.fetchUser(any())).willReturn(new KakaoUserDTO(1L, null), new KakaoUserDTO(2L, "가".repeat(29) + "😀😀"));
        given(memberRepository.findByKakaoId(any())).willReturn(Optional.empty());
        given(memberRepository.save(any(Member.class))).willAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.login("a").member().nickname()).isEqualTo("오디세이 회원");
        String cut = service.login("b").member().nickname();
        assertThat(cut.codePointCount(0, cut.length())).isEqualTo(30);
        assertThat(cut).endsWith("😀"); // 이모지를 반으로 자르지 않는다
    }
}
