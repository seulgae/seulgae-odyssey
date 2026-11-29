package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.time.LocalDate;

import com.seulgae.odyssey.global.security.LoginMember;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * 실제 PostgreSQL 에서 Flyway 마이그레이션 → 회원가입/로그인 → 각 API → 대시보드 집계까지 확인한다.
 * 테스트 메서드마다 트랜잭션을 롤백하므로 개발 DB 에 데이터가 남지 않는다.
 * 기본 test 태스크에서는 제외되며 `gradlew dbTest` 로만 실행된다.
 *
 * @author seulgae
 * @version 1.0, 선택한 할 일에 한정한 삭제 및 회원 범위 검증
 * @see com.seulgae.odyssey.dashboard.controller.DashboardController
 */
@Tag("db")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Transactional
class ApiFlowDbTest {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    @Test
    void migrationCreatedTablesOwnedByOwnerRoleWithAppDml() {
        assertThat(jdbc.queryForObject(
                "SELECT has_table_privilege(current_user, 'odyssey.flyway_schema_history', 'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER,MAINTAIN')",
                Boolean.class)).isFalse();

        for (String table : new String[] {"tb_odsy_member", "tb_odsy_todo", "tb_odsy_study",
                "tb_odsy_job_application"}) {
            assertThat(jdbc.queryForObject(
                    "SELECT tableowner FROM pg_tables WHERE schemaname = 'odyssey' AND tablename = ?",
                    String.class, table)).isEqualTo("odyssey_owner");
            // Default Privileges 로 앱 계정에 DML 이 자동 부여됐는지 (Phase 01 미검증 항목)
            assertThat(jdbc.queryForObject(
                    "SELECT has_table_privilege(current_user, 'odyssey.' || ?, 'SELECT,INSERT,UPDATE,DELETE')",
                    Boolean.class, table)).isTrue();
        }
    }

    @Test
    void signupLoginAndDuplicateRules() {
        long memberId = signup("flow_user1");

        assertThat(post("/api/v1/auth/signup", null,
                "{\"loginId\":\"flow_user1\",\"password\":\"password123\",\"nickname\":\"중복\"}"))
                .hasStatus(409);
        assertThat(post("/api/v1/auth/login", null, "{\"loginId\":\"flow_user1\",\"password\":\"wrong-pass\"}"))
                .hasStatus(401);
        assertThat(post("/api/v1/auth/login", null, "{\"loginId\":\"flow_user1\",\"password\":\"password123\"}"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.memberId").isEqualTo((int) memberId);

        String hash = jdbc.queryForObject("SELECT password_hash FROM tb_odsy_member WHERE member_id = ?",
                String.class, memberId);
        assertThat(hash).startsWith("{bcrypt}").doesNotContain("password123");
    }

    @Test
    void domainApisAndDashboardWorkPerMember() {
        LoginMember me = member(signup("flow_user2"));
        LoginMember other = member(signup("flow_user3"));
        String today = LocalDate.now(java.time.ZoneId.of("Asia/Seoul")).toString();

        long todoId = idOf(post("/api/v1/todos", me,
                "{\"title\":\"이력서 업데이트\",\"dueDate\":\"" + today + "\",\"priority\":\"HIGH\"}"));
        post("/api/v1/todos", me, "{\"title\":\"운동\"}");
        post("/api/v1/studies", me, "{\"title\":\"토비의 스프링\",\"unit\":\"챕터\",\"totalAmount\":10,\"currentAmount\":5}");
        post("/api/v1/job-applications", me, "{\"companyName\":\"슬개테크\",\"status\":\"APPLIED\"}");

        assertThat(mvc.patch().uri("/api/v1/todos/{id}/completed", todoId).with(user(me)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"completed\":true}"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.completed").isEqualTo(true);

        // 이 테스트는 전체가 하나의 트랜잭션이라 JPA 변경(완료 처리)이 아직 DB 에 반영(flush)되지 않았다.
        // MyBatis 는 Hibernate 영속성 컨텍스트를 거치지 않고 DB 를 직접 읽으므로 먼저 flush 해야 보인다.
        // (실제 요청은 API 호출마다 트랜잭션이 커밋되므로 이 문제가 없다.)
        entityManager.flush();

        MvcTestResult dashboard = mvc.get().uri("/api/v1/dashboard").with(user(me)).exchange();
        assertThat(dashboard).hasStatusOk();
        assertThat(dashboard).bodyJson().extractingPath("$.todo.openCount").isEqualTo(1);
        assertThat(dashboard).bodyJson().extractingPath("$.todo.completedCount").isEqualTo(1);
        assertThat(dashboard).bodyJson().extractingPath("$.study.averageProgress").isEqualTo(50);
        assertThat(dashboard).bodyJson().extractingPath("$.jobStatusCounts.APPLIED").isEqualTo(1);
        assertThat(dashboard).bodyJson().extractingPath("$.recentJobApplications[0].appliedDate").isNotNull();

        // 다른 회원은 내 데이터를 볼 수도, 바꿀 수도 없다.
        assertThat(mvc.get().uri("/api/v1/todos").with(user(other)))
                .hasStatusOk().bodyJson().extractingPath("$.length()").isEqualTo(0);
        assertThat(mvc.delete().uri("/api/v1/todos/{id}", todoId).with(user(other)).with(csrf()))
                .hasStatus(404);
    }

    /** 선택한 내 할 일만 삭제되고 동일한 요청을 반복해도 결과가 유지되는지 검증한다. */
    @Test
    void deleteSelectedTodosLeavesUnselectedAndOtherMembersTodos() {
        LoginMember me = member(signup("flow_bulk_owner"));
        LoginMember other = member(signup("flow_bulk_other"));
        long first = idOf(post("/api/v1/todos", me, "{\"title\":\"진행 중 1\"}"));
        long second = idOf(post("/api/v1/todos", me, "{\"title\":\"완료 2\"}"));
        long open = idOf(post("/api/v1/todos", me, "{\"title\":\"진행 중\"}"));
        long otherCompleted = idOf(post("/api/v1/todos", other, "{\"title\":\"다른 회원 완료\"}"));
        markCompleted(me, second);
        markCompleted(other, otherCompleted);

        String request = "{\"ids\":[" + first + "," + second + "," + otherCompleted + "]}";
        assertThat(post("/api/v1/todos/bulk-delete", me, "{\"ids\":[]}")).hasStatus(400);
        assertThat(post("/api/v1/todos/bulk-delete", me, request)).hasStatus(204);
        assertThat(post("/api/v1/todos/bulk-delete", me, request)).hasStatus(204);
        assertThat(mvc.get().uri("/api/v1/todos").with(user(me)))
                .hasStatusOk().bodyJson().extractingPath("$.length()").isEqualTo(1);
        assertThat(mvc.get().uri("/api/v1/todos").with(user(me)))
                .hasStatusOk().bodyJson().extractingPath("$[0].id").isEqualTo((int) open);
        assertThat(mvc.get().uri("/api/v1/todos").with(user(other)))
                .hasStatusOk().bodyJson().extractingPath("$[0].id").isEqualTo((int) otherCompleted);
    }

    /**
     * 테스트에서 특정 회원의 할 일을 완료 처리한다.
     *
     * @param member 요청할 회원
     * @param todoId 완료 처리할 할 일 ID
     */
    private void markCompleted(LoginMember member, long todoId) {
        assertThat(mvc.patch().uri("/api/v1/todos/{id}/completed", todoId).with(user(member)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"completed\":true}"))
                .hasStatusOk();
    }

    private long signup(String loginId) {
        MvcTestResult result = post("/api/v1/auth/signup", null,
                "{\"loginId\":\"" + loginId + "\",\"password\":\"password123\",\"nickname\":\"테스터\"}");
        assertThat(result).hasStatus(201);
        return idOf(result, "memberId");
    }

    private LoginMember member(long memberId) {
        return new LoginMember(memberId, "tester" + memberId, "테스터", null, LoginMember.LoginType.PASSWORD);
    }

    private MvcTestResult post(String uri, LoginMember as, String json) {
        var request = mvc.post().uri(uri).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json);
        if (as != null) {
            request = request.with(user(as));
        }
        return request.exchange();
    }

    private long idOf(MvcTestResult result) {
        return idOf(result, "id");
    }

    private long idOf(MvcTestResult result, String field) {
        try {
            String body = result.getResponse().getContentAsString();
            return Long.parseLong(body.replaceAll(".*\"" + field + "\":(\\d+).*", "$1"));
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
