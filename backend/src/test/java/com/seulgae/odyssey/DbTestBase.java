package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.io.UnsupportedEncodingException;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * DB 테스트 공통 도우미 (문제집·채용 공고). 회원 가입, 요청 보내기, 샘플 md를 제공한다.
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see BookFlowDbTest
 */
@Tag("db")
// 다른 DB 테스트는 Outbox 저장까지 확인하므로 켠다 (실제 Kafka 연결은 하지 않음)
@SpringBootTest(properties = "odyssey.push.outbox.enabled=true")
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Transactional
abstract class DbTestBase {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired
    protected MockMvcTester mvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected jakarta.persistence.EntityManager entityManager;

    /** 2챕터, 문제 3개 (1장: 객관식 1 + 서술형 1, 2장: 객관식 1) */
    protected static String sampleMd(String title, String category) {
        return """
                # %s

                ```book
                {"category": "%s", "description": "%s 설명", "tags": ["Java", "Spring"]}
                ```

                책 소개 문단.

                ## 1장. 기본
                본문 1

                ```question
                {"type": "choice", "question": "1번 질문", "options": ["가", "나", "다"], "answer": 2, "explanation": "해설1"}
                ```

                ```question
                {"type": "essay", "question": "2번 질문", "modelAnswer": "모범답안", "criteria": ["기준1"]}
                ```

                ## 2장. 심화
                본문 2

                ```question
                {"type": "choice", "question": "3번 질문", "options": ["A", "B"], "answer": 1}
                ```
                """.formatted(title, category, title);
    }

    protected static String bookBody(String markdown, boolean subscribe) {
        return JSON.writeValueAsString(java.util.Map.of("markdown", markdown, "subscribe", subscribe));
    }

    protected LoginMember signup(String loginId) {
        MvcTestResult result = mvc.post().uri("/api/v1/auth/signup").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"loginId\":\"" + loginId + "\",\"password\":\"password123\",\"nickname\":\"테스터\"}")
                .exchange();
        assertThat(result).hasStatus(201);
        long memberId = json(result).get("memberId").asLong();
        return new LoginMember(memberId, loginId, "테스터", null, LoginMember.LoginType.PASSWORD);
    }

    protected long createBook(LoginMember as, String title, String category, boolean subscribe) {
        MvcTestResult result = send("POST", "/api/v1/books", as, bookBody(sampleMd(title, category), subscribe));
        assertThat(result).hasStatus(201);
        return json(result).get("bookId").asLong();
    }

    protected MvcTestResult get(String uri, LoginMember as) {
        return mvc.get().uri(uri).with(user(as)).exchange();
    }

    // 쿼리 파라미터를 이름·값 쌍으로 넘긴다 (URL 문자열에 직접 쓰면 인코딩이 꼬일 수 있다)
    protected MvcTestResult getWithParams(String uri, LoginMember as, String... nameValues) {
        var request = mvc.get().uri(uri).with(user(as));
        for (int i = 0; i < nameValues.length; i += 2) {
            request = request.param(nameValues[i], nameValues[i + 1]);
        }
        return request.exchange();
    }

    protected MvcTestResult send(String method, String uri, LoginMember as, String body) {
        var request = switch (method) {
            case "POST" -> mvc.post().uri(uri);
            case "PUT" -> mvc.put().uri(uri);
            case "PATCH" -> mvc.patch().uri(uri);
            case "DELETE" -> mvc.delete().uri(uri);
            default -> throw new IllegalArgumentException(method);
        };
        request = request.with(csrf()).with(user(as));
        if (body != null) {
            request = request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return request.exchange();
    }

    protected static JsonNode json(MvcTestResult result) {
        try {
            return JSON.readTree(result.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    // JPA 변경은 flush 해야 JDBC 조회에 보인다 (같은 테스트 트랜잭션 안)
    protected long count(String sql, Object... args) {
        entityManager.flush();
        Long value = jdbc.queryForObject(sql, Long.class, args);
        return value == null ? 0 : value;
    }
}
