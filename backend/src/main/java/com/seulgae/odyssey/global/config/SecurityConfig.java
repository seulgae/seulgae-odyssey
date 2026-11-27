package com.seulgae.odyssey.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

/**
 * 세션(쿠키) 기반 인증 설정.
 * - 프론트엔드와 백엔드가 같은 Origin(/api Proxy)이므로 JWT 없이 HttpOnly 세션 쿠키를 사용한다.
 * - CSRF: XSRF-TOKEN 쿠키 → X-XSRF-TOKEN 헤더 (csrf.spa())
 * - 인증 실패는 로그인 페이지 리다이렉트 대신 401 로 응답한다.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.member.controller.AuthController
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * URL 별 접근 권한, CSRF, 401 응답, 로그아웃을 설정한다.
     *
     * @param http (HttpSecurity) 보안 설정 빌더
     * @return 보안 필터 체인
     * @exception Exception 설정 구성 실패 시
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/v1/health", "/api/v1/auth/csrf", "/api/v1/auth/me",
                                "/api/v1/auth/providers", "/api/v1/auth/kakao/login", "/api/v1/auth/kakao/callback",
                                "/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/signup", "/api/v1/auth/login").permitAll()
                        .anyRequest().authenticated())
                .csrf(csrf -> csrf.spa())
                .exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .securityContext(context -> context.securityContextRepository(securityContextRepository()))
                .logout(logout -> logout
                        .logoutUrl("/api/v1/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable());
        return http.build();
    }

    /**
     * 로그인 정보(SecurityContext)를 HTTP 세션에 저장하는 저장소.
     *
     * @return 세션 기반 저장소
     */
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /**
     * 비밀번호 해시 인코더. 기본 bcrypt, 저장 형식 "{bcrypt}..." 덕분에 나중에 알고리즘을 바꿔도 기존 해시를 읽을 수 있다.
     *
     * @return DelegatingPasswordEncoder
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        // 기본 bcrypt. 저장 형식 "{bcrypt}..." 덕분에 나중에 알고리즘을 바꿔도 기존 해시를 읽을 수 있다.
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /**
     * 아이디/비밀번호 인증기. 로그인 API 가 직접 호출한다.
     *
     * @param userDetailsService (UserDetailsService) 회원 조회
     * @param passwordEncoder (PasswordEncoder) 비밀번호 비교
     * @return 인증 관리자
     */
    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService,
                                                       PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }
}
