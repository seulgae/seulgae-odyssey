package com.seulgae.odyssey.incident;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 장애 과제 테스트용 AI 답변 샘플.
 *
 * @author seulgae
 * @version 1.0, 장애 과제 (SM 유지보수 실습)
 * @see DevIncidentParserTest
 */
public final class IncidentSamples {

    /** 정답 JSON (봉인 전) */
    public static final String ANSWER = """
            {"rootCauses": [{"location": "src/main/resources/mapper/NoticeMapper.xml#selectNoticePage",
              "cause": "깊은 페이지 OFFSET 과 정렬 컬럼 인덱스 없음", "howToFind": "EXPLAIN ANALYZE"}],
             "hints": ["SQL 로그를 켜 보세요", "실행 계획을 보세요", "정렬 컬럼을 보세요"],
             "fixDirection": "키셋 페이징 + 인덱스", "acceptance": ["p95 1초 이내", "응답 동일"],
             "wrongFixes": ["타임아웃 증가"], "learning": "인덱스와 페이징", "interviewPoint": "EXPLAIN 으로 원인 확인", "notes": "실패 확인"}
            """;

    private IncidentSamples() {
    }

    /**
     * 정답을 Base64 로 봉인한다.
     *
     * @param answer (String) 정답 JSON
     * @return Base64 한 줄
     */
    public static String seal(String answer) {
        return Base64.getEncoder().encodeToString(answer.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 출제 답변 (```json 블록).
     *
     * @param sealed (String) 봉인한 정답
     * @return AI 답변 원문
     */
    public static String ticket(String sealed) {
        return """
                ```json
                {"version": 1, "incident": {
                  "title": "공지사항 목록 조회 지연 민원", "branch": "incident/20261202-notice-list", "commit": "abc1234",
                  "complaint": "공지 목록 뒤쪽 페이지가 너무 느려요.", "feature": "공지사항 목록 API",
                  "reproduce": ["1. seed.sql 실행", "2. Swagger GET /api/v1/notices?page=2000"],
                  "dataSetup": "deploy/dev/incidents/notice-list/seed.sql", "target": "p95 1초 이내",
                  "checklist": ["응답 내용이 같을 것"], "symptomTest": "mvn test -Dgroups=incident",
                  "sealedAnswer": "%s"}}
                ```
                """.formatted(sealed);
    }

    /**
     * 검증 답변 (```json 블록).
     *
     * @param verdict (String) PASS / REWORK
     * @return AI 답변 원문
     */
    public static String verification(String verdict) {
        return """
                ```json
                {"version": 1, "verification": {"verdict": "%s", "summary": "요약",
                  "checks": [{"item": "증상 테스트", "passed": true, "evidence": "통과"}],
                  "before": "8.2초", "after": "0.12초", "review": "좋아요", "nextStudy": "커버링 인덱스"}}
                ```
                """.formatted(verdict);
    }
}
