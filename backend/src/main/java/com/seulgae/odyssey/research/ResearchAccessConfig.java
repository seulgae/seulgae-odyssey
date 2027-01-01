package com.seulgae.odyssey.research;

import java.time.Clock;

import com.seulgae.odyssey.global.error.ForbiddenException;
import com.seulgae.odyssey.global.security.LoginMember;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.Authentication;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** 운영 DB에서 연결한 회원만 기존 연구소 데이터에 접근하도록 한다. */
@Configuration
@ConditionalOnProperty(name = "odyssey.research.enabled", havingValue = "true")
public class ResearchAccessConfig implements WebMvcConfigurer {
    private final JdbcClient jdbc;

    public ResearchAccessConfig(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Bean
    Clock researchClock() {
        return Clock.systemUTC();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if (request.getUserPrincipal() instanceof Authentication auth
                        && auth.getPrincipal() instanceof LoginMember member && isOwner(member.memberId())) {
                    return true;
                }
                throw new ForbiddenException("이 계정에 연결된 취업 준비 자료가 없어요.");
            }
        }).addPathPatterns("/api/v1/research/lab/**");
    }

    private boolean isOwner(long memberId) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM odyssey.tb_odsy_research_owner WHERE member_id = :memberId)
                """)
                .param("memberId", memberId)
                .query(Boolean.class)
                .single();
    }
}
