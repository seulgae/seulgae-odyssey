package com.seulgae.odyssey.global.health;

import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.odyssey.global.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * Web 계층만 로딩하는 슬라이스 테스트. DataSource / JPA / MyBatis 를 띄우지 않으므로 DB 없이 실행된다.
 * 실제 보안 설정을 함께 올려서 /api/v1/health 가 로그인 없이 열려 있는지도 확인한다.
 *
 * @author seulgae
 * @version 1.0, Phase 01 초기 환경 구성
 * @see com.seulgae.odyssey.global.health.HealthController
 */
@WebMvcTest(HealthController.class)
@Import(SecurityConfig.class)
class HealthControllerTest {

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void healthReturnsUpWithoutLogin() {
        assertThat(mvc.get().uri("/api/v1/health"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.status").isEqualTo("UP");
    }
}
