package com.seulgae.odyssey.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.seulgae.odyssey.global.config.SecurityConfig;
import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.global.security.LoginMember.LoginType;
import com.seulgae.odyssey.member.controller.AuthController;
import com.seulgae.odyssey.member.dto.KakaoLoginResultDTO;
import com.seulgae.odyssey.member.service.AuthService;
import com.seulgae.odyssey.member.service.KakaoLoginService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * 카카오 로그인 API 흐름 검증 (카카오 호출·DB 없이 실행).
 * 설정이 없으면 숨김/404, state 쿠키 발급과 대조, 성공 시 세션 로그인, 실패 시 안내 주소로 이동을 확인한다.
 *
 * @author seulgae
 * @version 1.0, 카카오 로그인
 * @see com.seulgae.odyssey.member.controller.AuthController
 */
@WebMvcTest(controllers = AuthController.class)
@Import(SecurityConfig.class)
class KakaoAuthControllerTest {

    private static final LoginMember KAKAO_MEMBER = new LoginMember(7L, null, "카카오 슬개", null, LoginType.KAKAO);

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private KakaoLoginService kakaoLoginService;

    @Test
    void disabledKakaoIsHiddenAndLoginReturns404() {
        given(kakaoLoginService.enabled()).willReturn(false);

        assertThat(mvc.get().uri("/api/v1/auth/providers"))
                .hasStatusOk().bodyJson().extractingPath("$.kakao").isEqualTo(false);
        assertThat(mvc.get().uri("/api/v1/auth/kakao/login")).hasStatus(404);
    }

    @Test
    void loginRedirectsToKakaoWithStateCookie() {
        given(kakaoLoginService.enabled()).willReturn(true);
        given(kakaoLoginService.authorizeUrl(any())).willAnswer(
                invocation -> "https://kauth.kakao.com/oauth/authorize?state=" + invocation.getArgument(0));

        MvcTestResult result = mvc.get().uri("/api/v1/auth/kakao/login").exchange();

        assertThat(result).hasStatus(302);
        String setCookie = result.getResponse().getHeader("Set-Cookie");
        assertThat(setCookie).startsWith("odsy_kakao_state=").contains("HttpOnly", "SameSite=Lax",
                "Path=/api/v1/auth/kakao", "Max-Age=600");
        String state = setCookie.substring("odsy_kakao_state=".length(), setCookie.indexOf(';'));
        assertThat(result.getResponse().getRedirectedUrl()).endsWith("state=" + state);
        assertThat(state).hasSizeGreaterThanOrEqualTo(32); // 24바이트 무작위 값
    }

    @Test
    void callbackWithWrongOrMissingStateFails() {
        given(kakaoLoginService.enabled()).willReturn(true);

        assertThat(mvc.get().uri("/api/v1/auth/kakao/callback?code=abc&state=forged")
                .cookie(new Cookie("odsy_kakao_state", "original")))
                .hasStatus(302).hasRedirectedUrl("/?login=kakao-failed");
        assertThat(mvc.get().uri("/api/v1/auth/kakao/callback?code=abc&state=original"))
                .hasStatus(302).hasRedirectedUrl("/?login=kakao-failed");
        assertThat(mvc.get().uri("/api/v1/auth/kakao/callback?error=access_denied&state=original")
                .cookie(new Cookie("odsy_kakao_state", "original")))
                .hasStatus(302).hasRedirectedUrl("/?login=kakao-failed");
        verify(kakaoLoginService, never()).login(any());
    }

    @Test
    void callbackLogsInAndKeepsSession() {
        given(kakaoLoginService.enabled()).willReturn(true);
        given(kakaoLoginService.login("abc")).willReturn(new KakaoLoginResultDTO(KAKAO_MEMBER, true));

        MvcTestResult callback = mvc.get().uri("/api/v1/auth/kakao/callback?code=abc&state=s1")
                .cookie(new Cookie("odsy_kakao_state", "s1")).exchange();

        assertThat(callback).hasStatus(302).hasRedirectedUrl("/?welcome=kakao");
        assertThat(callback.getResponse().getHeader("Set-Cookie")).contains("odsy_kakao_state=", "Max-Age=0");

        MockHttpSession session = (MockHttpSession) callback.getRequest().getSession(false);
        assertThat(mvc.get().uri("/api/v1/auth/me").session(session))
                .hasStatusOk().bodyJson()
                .hasPathSatisfying("$.nickname", nickname -> assertThat(nickname).isEqualTo("카카오 슬개"))
                .hasPathSatisfying("$.loginType", type -> assertThat(type).isEqualTo("KAKAO"));
    }

    @Test
    void kakaoFailureRedirectsWithoutSession() {
        given(kakaoLoginService.enabled()).willReturn(true);
        given(kakaoLoginService.login("abc")).willThrow(new IllegalStateException("카카오 응답 오류"));

        MvcTestResult callback = mvc.get().uri("/api/v1/auth/kakao/callback?code=abc&state=s1")
                .cookie(new Cookie("odsy_kakao_state", "s1")).exchange();

        assertThat(callback).hasStatus(302).hasRedirectedUrl("/?login=kakao-failed");
        assertThat(callback.getRequest().getSession(false)).isNull();
    }
}
