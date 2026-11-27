package com.seulgae.odyssey.member.controller;

import java.net.URI;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.member.dto.KakaoLoginResultDTO;
import com.seulgae.odyssey.member.dto.LoginRequestDTO;
import com.seulgae.odyssey.member.dto.MemberViewDTO;
import com.seulgae.odyssey.member.dto.SignupRequestDTO;
import com.seulgae.odyssey.member.service.AuthService;
import com.seulgae.odyssey.member.service.KakaoLoginService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 인증 API (회원가입, 아이디 로그인, 카카오 로그인, 현재 회원, CSRF 토큰).
 * 로그아웃(POST /api/v1/auth/logout)은 Spring Security LogoutFilter 가 처리한다.
 * 어느 방식으로 로그인하든 같은 세션(tb_odsy_session)에 LoginMember 를 저장한다.
 *
 * @author seulgae
 * @version 1.1, 카카오 로그인 추가
 * @see com.seulgae.odyssey.global.config.SecurityConfig
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);
    private static final String STATE_COOKIE = "odsy_kakao_state";
    private static final String KAKAO_PATH = "/api/v1/auth/kakao";
    private static final Duration STATE_TTL = Duration.ofMinutes(10);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AuthService authService;
    private final KakaoLoginService kakaoLoginService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final SecurityContextHolderStrategy contextHolderStrategy = SecurityContextHolder.getContextHolderStrategy();
    private final boolean secureCookie;

    public AuthController(AuthService authService, KakaoLoginService kakaoLoginService,
                          AuthenticationManager authenticationManager,
                          SecurityContextRepository securityContextRepository,
                          @Value("${server.servlet.session.cookie.secure:false}") boolean secureCookie) {
        this.authService = authService;
        this.kakaoLoginService = kakaoLoginService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.secureCookie = secureCookie;
    }

    /**
     * GET /api/v1/auth/csrf — CSRF 토큰 쿠키(XSRF-TOKEN)를 발급한다. 프론트엔드가 첫 POST 전에 부른다.
     *
     * @param csrfToken (CsrfToken) 지연 로딩된 CSRF 토큰
     * @return 204 No Content
     */
    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf(CsrfToken csrfToken) {
        csrfToken.getToken(); // 지연 로딩된 토큰을 실제로 읽어야 쿠키가 내려간다.
        return ResponseEntity.noContent().build();
    }

    /**
     * GET /api/v1/auth/providers — 사용할 수 있는 로그인 방식. 프론트엔드가 카카오 버튼을 보일지 정한다.
     *
     * @return {"kakao": true/false}
     */
    @GetMapping("/providers")
    public Map<String, Boolean> providers() {
        return Map.of("kakao", kakaoLoginService.enabled());
    }

    /**
     * GET /api/v1/auth/me — 현재 로그인 회원을 조회한다. 로그인 전이면 401 (프론트엔드가 로그인 팝업을 띄우는 기준).
     *
     * @param loginMember (LoginMember) 로그인 회원 (로그인 전이면 null)
     * @return 회원 정보 또는 401
     */
    @GetMapping("/me")
    public ResponseEntity<MemberViewDTO> me(@AuthenticationPrincipal LoginMember loginMember) {
        if (loginMember == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(MemberViewDTO.from(loginMember));
    }

    /**
     * POST /api/v1/auth/signup — 회원가입 후 바로 로그인 상태로 만든다.
     *
     * @param request (SignupRequestDTO) 가입 정보
     * @param httpRequest (HttpServletRequest) 세션 저장용
     * @param httpResponse (HttpServletResponse) 세션 저장용
     * @return 201 + 회원 정보
     * @exception com.seulgae.odyssey.global.error.ConflictException 아이디가 이미 있을 때
     */
    @PostMapping("/signup")
    public ResponseEntity<MemberViewDTO> signup(@Valid @RequestBody SignupRequestDTO request,
                                                 HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        authService.signup(request);
        MemberViewDTO body = authenticate(request.loginId(), request.password(), httpRequest, httpResponse);
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    /**
     * POST /api/v1/auth/login — 아이디/비밀번호로 로그인한다.
     *
     * @param request (LoginRequestDTO) 로그인 정보
     * @param httpRequest (HttpServletRequest) 세션 저장용
     * @param httpResponse (HttpServletResponse) 세션 저장용
     * @return 회원 정보
     * @exception org.springframework.security.authentication.BadCredentialsException 아이디 또는 비밀번호가 틀릴 때
     */
    @PostMapping("/login")
    public MemberViewDTO login(@Valid @RequestBody LoginRequestDTO request,
                                HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        return authenticate(request.loginId(), request.password(), httpRequest, httpResponse);
    }

    /**
     * GET /api/v1/auth/kakao/login — 카카오 로그인 화면으로 보낸다.
     * 무작위 state 를 10분짜리 HttpOnly 쿠키에 두고, 콜백에서 같은 값인지 확인한다. (로그인 위조 방지)
     *
     * @return 302 → 카카오 인가 화면 (카카오 로그인이 꺼져 있으면 404)
     */
    @GetMapping("/kakao/login")
    public ResponseEntity<Void> kakaoLogin() {
        if (!kakaoLoginService.enabled()) {
            return ResponseEntity.notFound().build();
        }
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(kakaoLoginService.authorizeUrl(state)))
                .header(HttpHeaders.SET_COOKIE, stateCookie(state, STATE_TTL).toString())
                .build();
    }

    /**
     * GET /api/v1/auth/kakao/callback — 카카오가 돌려보낸 인가 코드로 로그인(처음이면 가입)하고 첫 화면으로 돌아간다.
     * 실패하면 "/?login=kakao-failed" 로 돌아가 로그인 팝업이 안내 문구를 보여준다.
     *
     * @param code (String) 인가 코드 (사용자가 취소하면 없음)
     * @param state (String) 로그인 화면으로 보낼 때 만든 state
     * @param error (String) 카카오가 보낸 오류 코드 (예: access_denied)
     * @param expectedState (String) state 쿠키 값
     * @param request (HttpServletRequest) 세션 저장용
     * @param response (HttpServletResponse) 세션 저장용
     * @return 302 → "/" (성공, 처음 가입이면 "/?welcome=kakao") 또는 "/?login=kakao-failed"
     */
    @GetMapping("/kakao/callback")
    public ResponseEntity<Void> kakaoCallback(@RequestParam(required = false) String code,
                                              @RequestParam(required = false) String state,
                                              @RequestParam(required = false) String error,
                                              @CookieValue(name = STATE_COOKIE, required = false) String expectedState,
                                              HttpServletRequest request, HttpServletResponse response) {
        String clearState = stateCookie("", Duration.ZERO).toString();
        if (!kakaoLoginService.enabled() || error != null || code == null || state == null
                || expectedState == null || !expectedState.equals(state)) {
            return redirect("/?login=kakao-failed", clearState);
        }
        try {
            KakaoLoginResultDTO result = kakaoLoginService.login(code);
            startSession(result.member(), request, response);
            return redirect(result.signedUp() ? "/?welcome=kakao" : "/", clearState);
        } catch (RuntimeException e) {
            // 인가 코드·토큰 같은 민감한 값은 남기지 않고 예외 종류만 기록한다.
            log.warn("카카오 로그인 실패: {}", e.getClass().getSimpleName());
            return redirect("/?login=kakao-failed", clearState);
        }
    }

    /*
     * 아이디/비밀번호 검증 후 로그인 세션을 시작한다.
     */
    private MemberViewDTO authenticate(String loginId, String password,
                                        HttpServletRequest request, HttpServletResponse response) {
        Authentication result = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(loginId, password));
        LoginMember principal = ((LoginMember) result.getPrincipal()).withoutPassword();
        startSession(principal, request, response);
        return MemberViewDTO.from(principal);
    }

    /*
     * SecurityContext 를 세션에 저장한다. (아이디 로그인·카카오 로그인 공통)
     * 세션 고정 공격을 막기 위해 로그인 직후 세션 ID 를 새로 발급한다.
     */
    private void startSession(LoginMember principal, HttpServletRequest request, HttpServletResponse response) {
        SecurityContext context = contextHolderStrategy.createEmptyContext();
        context.setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
        contextHolderStrategy.setContext(context);

        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        securityContextRepository.saveContext(context, request, response);
    }

    // state 쿠키는 카카오 경로에서만 보내지도록 path 를 좁히고, 다른 사이트에서 읽거나 보낼 수 없게 한다.
    private ResponseCookie stateCookie(String value, Duration maxAge) {
        return ResponseCookie.from(STATE_COOKIE, value)
                .httpOnly(true).secure(secureCookie).sameSite("Lax")
                .path(KAKAO_PATH).maxAge(maxAge).build();
    }

    private static ResponseEntity<Void> redirect(String location, String setCookie) {
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(location))
                .header(HttpHeaders.SET_COOKIE, setCookie).build();
    }
}
