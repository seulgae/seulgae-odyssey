package com.seulgae.odyssey.research;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import com.seulgae.odyssey.global.config.SecurityConfig;
import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.research.note.controller.NoteController;
import com.seulgae.odyssey.research.note.service.NoteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** 연결된 오디세이 회원만 연구소의 글과 필기에 접근할 수 있다. */
@WebMvcTest(controllers = {ResearchAccessController.class, NoteController.class},
        properties = "odyssey.research.enabled=true")
@Import({SecurityConfig.class, ResearchAccessConfig.class})
class ResearchAccessTest {
    private static final String NOTES = "/api/v1/research/lab/posts/sample/notes";
    private static final LoginMember OWNER = new LoginMember(1L, "owner", "연구소 회원", null);
    private static final LoginMember OTHER = new LoginMember(2L, "other", "미연결 회원", null);

    @Autowired
    private MockMvcTester mvc;
    @MockitoBean
    private JdbcClient jdbc;
    @MockitoBean
    private NoteService notes;
    @MockitoBean
    private UserDetailsService users;

    @Test
    void checksMembershipForBothReadAndWrite() {
        var statement = mock(JdbcClient.StatementSpec.class);
        when(jdbc.sql(contains("odyssey.tb_odsy_research_owner"))).thenReturn(statement);
        stubMembership(statement, OWNER, true);
        stubMembership(statement, OTHER, false);

        assertThat(mvc.get().uri(NOTES)).hasStatus(401);
        assertThat(mvc.get().uri(NOTES).with(user(OTHER))).hasStatus(403);
        assertThat(mvc.delete().uri(NOTES + "/1").with(user(OTHER)).with(csrf())).hasStatus(403);
        assertThat(mvc.get().uri(NOTES).with(user(OWNER))).hasStatusOk();
        assertThat(mvc.delete().uri(NOTES + "/1").with(user(OWNER)).with(csrf())).hasStatus(204);
    }

    private void stubMembership(JdbcClient.StatementSpec statement, LoginMember member, boolean connected) {
        var bound = mock(JdbcClient.StatementSpec.class);
        @SuppressWarnings("unchecked")
        JdbcClient.MappedQuerySpec<Boolean> result = mock(JdbcClient.MappedQuerySpec.class);
        when(statement.param("memberId", member.memberId())).thenReturn(bound);
        when(bound.query(Boolean.class)).thenReturn(result);
        when(result.single()).thenReturn(connected);
    }
}
