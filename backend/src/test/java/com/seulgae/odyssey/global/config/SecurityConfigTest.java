package com.seulgae.odyssey.global.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.time.OffsetDateTime;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.member.controller.AuthController;
import com.seulgae.odyssey.member.service.AuthService;
import com.seulgae.odyssey.member.service.KakaoLoginService;
import com.seulgae.odyssey.todo.controller.TodoController;
import com.seulgae.odyssey.todo.dto.TodoViewDTO;
import com.seulgae.odyssey.todo.entity.TodoPriority;
import com.seulgae.odyssey.todo.service.TodoFeedbackService;
import com.seulgae.odyssey.todo.service.TodoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * 보안 규칙 검증 (DB 없이 실행).
 * 로그인 전 401, CSRF 토큰 없는 변경 요청 403, 정상 요청 2xx 를 확인한다.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.global.config.SecurityConfig
 */
@WebMvcTest(controllers = {TodoController.class, AuthController.class})
@Import(SecurityConfig.class)
class SecurityConfigTest {

    private static final LoginMember ME = new LoginMember(1L, "seulgae", "슬개", null, LoginMember.LoginType.PASSWORD);

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private KakaoLoginService kakaoLoginService;

    @MockitoBean
    private TodoService todoService;

    @MockitoBean
    private TodoFeedbackService todoFeedbackService;

    @Test
    void apiRequiresLogin() {
        assertThat(mvc.get().uri("/api/v1/todos")).hasStatus(401);
    }

    @Test
    void meReturns401BeforeLoginAnd200After() {
        assertThat(mvc.get().uri("/api/v1/auth/me")).hasStatus(401);
        assertThat(mvc.get().uri("/api/v1/auth/me").with(user(ME)))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.nickname").isEqualTo("슬개");
    }

    /**
     * 다른 테스트의 csrf() 후처리기가 공유 컨텍스트의 CsrfFilter 저장소를 테스트용으로 바꿔 두므로,
     * 실제 쿠키 저장소 동작을 보려면 새 컨텍스트에서 실행한다.
     */
    @Test
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.BEFORE_METHOD)
    void csrfEndpointIssuesTokenCookie() {
        // 프론트엔드가 JS 로 읽어 X-XSRF-TOKEN 헤더에 담아야 하므로 HttpOnly 가 아니어야 한다.
        var result = mvc.get().uri("/api/v1/auth/csrf").exchange();
        assertThat(result).hasStatus(204);
        assertThat(result.getResponse().getHeader("Set-Cookie"))
                .startsWith("XSRF-TOKEN=")
                .doesNotContainIgnoringCase("HttpOnly");
    }

    @Test
    void writeWithoutCsrfTokenIsForbidden() {
        assertThat(mvc.post().uri("/api/v1/todos").with(user(ME))
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"운동\"}"))
                .hasStatus(403);
    }

    @Test
    void writeWithCsrfTokenSucceedsForLoginMember() {
        given(todoService.create(eq(1L), any())).willReturn(new TodoViewDTO(10L, "운동", null, null,
                TodoPriority.MEDIUM, false, null, OffsetDateTime.now(), null, false, false, null, null, null, null));

        assertThat(mvc.post().uri("/api/v1/todos").with(user(ME)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"운동\"}"))
                .hasStatus(201)
                .bodyJson()
                .extractingPath("$.id").isEqualTo(10);
    }

    @Test
    void validationErrorReturnsProblemDetailWithMessage() {
        assertThat(mvc.post().uri("/api/v1/todos").with(user(ME)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"\"}"))
                .hasStatus(400)
                .bodyJson()
                .extractingPath("$.detail").isEqualTo("할 일을 입력해 주세요.");
    }
}
