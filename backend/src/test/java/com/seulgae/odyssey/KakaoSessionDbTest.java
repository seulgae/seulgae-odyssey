package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import com.seulgae.odyssey.member.entity.Member;
import com.seulgae.odyssey.member.repository.MemberRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * 카카오 회원(V4)과 DB 세션 저장(V5)을 실제 PostgreSQL 에서 확인한다.
 * 세션 저장소는 자체 트랜잭션으로 커밋하므로 테스트 트랜잭션 롤백 대신 끝난 뒤 직접 지운다.
 *
 * @author seulgae
 * @version 1.0, 카카오 로그인
 * @see com.seulgae.odyssey.member.service.impl.KakaoLoginServiceImpl
 */
@Tag("db")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class KakaoSessionDbTest {

    private static final long KAKAO_ID = 9_000_000_001L;
    private static final String LOGIN_ID = "session_tester";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM tb_odsy_session WHERE principal_name = ?", LOGIN_ID);
        jdbc.update("DELETE FROM tb_odsy_member WHERE kakao_id = ? OR login_id = ?", KAKAO_ID, LOGIN_ID);
    }

    @Test
    void newTablesAreOwnedByOwnerWithAppDml() {
        for (String table : new String[] {"tb_odsy_session", "tb_odsy_session_attributes"}) {
            assertThat(jdbc.queryForObject("SELECT tableowner FROM pg_tables WHERE schemaname = 'odyssey' AND tablename = ?",
                    String.class, table)).isEqualTo("odyssey_dev_owner");
            assertThat(jdbc.queryForObject("SELECT has_table_privilege(current_user, 'odyssey.' || ?, 'SELECT,INSERT,UPDATE,DELETE')",
                    Boolean.class, table)).isTrue();
        }
    }

    @Test
    void kakaoMemberIsSavedWithoutLoginIdAndKakaoIdIsUnique() {
        Member saved = memberRepository.save(Member.ofKakao(KAKAO_ID, "카카오 테스터"));

        assertThat(memberRepository.findByKakaoId(KAKAO_ID)).get()
                .satisfies(member -> {
                    assertThat(member.getId()).isEqualTo(saved.getId());
                    assertThat(member.getLoginId()).isNull();
                    assertThat(member.getPasswordHash()).isNull();
                });
        assertThatThrownBy(() -> memberRepository.saveAndFlush(Member.ofKakao(KAKAO_ID, "중복")))
                .isInstanceOf(DataIntegrityViolationException.class); // uk_odsy_member_kakao_id
    }

    @Test
    void memberWithoutAnyLoginMethodIsRejected() {
        assertThatThrownBy(() -> jdbc.update("INSERT INTO tb_odsy_member (nickname) VALUES ('로그인 수단 없음')"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_odsy_member_login_method");
    }

    @Test
    void loginSessionIsStoredInDatabase() {
        MvcTestResult signup = mvc.post().uri("/api/v1/auth/signup").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"loginId\":\"" + LOGIN_ID + "\",\"password\":\"password123\",\"nickname\":\"세션\"}")
                .exchange();
        assertThat(signup).hasStatus(201);

        // 세션은 메모리가 아니라 tb_odsy_session 에 저장되고, 쿠키(SESSION)로 다시 찾을 수 있다.
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tb_odsy_session WHERE principal_name = ?",
                Integer.class, LOGIN_ID)).isEqualTo(1);
        Cookie sessionCookie = signup.getResponse().getCookie("SESSION");
        assertThat(sessionCookie).isNotNull();
        assertThat(mvc.get().uri("/api/v1/auth/me").cookie(sessionCookie))
                .hasStatusOk().bodyJson().extractingPath("$.loginId").isEqualTo(LOGIN_ID);
    }
}
