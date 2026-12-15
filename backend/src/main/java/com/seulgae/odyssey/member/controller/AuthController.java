package com.seulgae.odyssey.member.controller;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.member.dto.LoginRequestDTO;
import com.seulgae.odyssey.member.dto.MemberViewDTO;
import com.seulgae.odyssey.member.dto.SignupRequestDTO;
import com.seulgae.odyssey.member.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 인증 API (회원가입, 아이디 로그인, 현재 회원, CSRF 토큰).
 * 로그아웃(POST /api/v1/auth/logout)은 Spring Security LogoutFilter 가 처리한다.
 * 로그인하면 세션(tb_odsy_session)에 LoginMember 를 저장한다.
 *
 * @author seulgae
 * @version 1.2, 카카오 로그인 제거
 * @see com.seulgae.odyssey.global.config.SecurityConfig
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final SecurityContextHolderStrategy contextHolderStrategy = SecurityContextHolder.getContextHolderStrategy();

    public AuthController(AuthService authService, AuthenticationManager authenticationManager,
                          SecurityContextRepository securityContextRepository) {
        this.authService = authService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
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
     * SecurityContext 를 세션에 저장한다.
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
}
