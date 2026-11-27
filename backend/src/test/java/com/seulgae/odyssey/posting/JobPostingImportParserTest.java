package com.seulgae.odyssey.posting;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.seulgae.odyssey.posting.dto.JobPostingParseResultDTO;
import com.seulgae.odyssey.posting.entity.CareerLevel;
import com.seulgae.odyssey.posting.entity.CompanyType;
import com.seulgae.odyssey.posting.service.impl.JobPostingImportParser;
import org.junit.jupiter.api.Test;

class JobPostingImportParserTest {

    private final JobPostingImportParser parser = new JobPostingImportParser();

    @Test
    void parsesJsonBlockWithChatter() {
        JobPostingParseResultDTO result = parser.parse("""
                찾은 공고입니다.
                ```json
                {"version": 1, "postings": [
                  {"companyName": "A사", "positionTitle": "백엔드", "postingUrl": "https://A.com/j/1?utm_source=gpt",
                   "careerLevel": "JUNIOR", "companyType": "STARTUP", "jobplanetRating": 3.8, "employeeCount": 120,
                   "deadlineDate": "2026-12-31", "remote": true, "tags": ["Java"]},
                  {"companyName": "B사", "positionTitle": "서버", "postingUrl": "https://b.com/2"}
                ]}
                ```
                도움이 되길!
                """);

        assertThat(result.errors()).isEmpty();
        assertThat(result.items()).hasSize(2);
        var first = result.items().get(0);
        assertThat(first.index()).isEqualTo(1);
        assertThat(first.urlKey()).isEqualTo("https://a.com/j/1");
        assertThat(first.careerLevel()).isEqualTo(CareerLevel.JUNIOR);
        assertThat(first.companyType()).isEqualTo(CompanyType.STARTUP);
        assertThat(first.jobplanetRating()).isEqualByComparingTo("3.8");
        assertThat(first.deadlineDate()).isEqualTo(LocalDate.of(2026, 12, 31));
        assertThat(first.remote()).isTrue();
        assertThat(result.items().get(1).careerLevel()).isEqualTo(CareerLevel.ANY);
    }

    @Test
    void missingRequiredReportsIndex() {
        JobPostingParseResultDTO result = parser.parse("""
                {"version": 1, "postings": [
                  {"companyName": "A", "positionTitle": "p", "postingUrl": "https://a.com/1"},
                  {"positionTitle": "p", "postingUrl": "https://a.com/2"}
                ]}
                """);

        assertThat(result.items()).hasSize(1);
        assertThat(result.errors()).contains("공고 #2: companyName이 필요합니다");
    }

    @Test
    void badEnumAndRange() {
        JobPostingParseResultDTO result = parser.parse("""
                {"version": 1, "postings": [
                  {"companyName": "A", "positionTitle": "p", "postingUrl": "https://a.com/1", "careerLevel": "X"},
                  {"companyName": "B", "positionTitle": "p", "postingUrl": "https://a.com/2", "jobplanetRating": 5.5},
                  {"companyName": "C", "positionTitle": "p", "postingUrl": "https://a.com/3", "jobplanetRating": 3.84}
                ]}
                """);

        assertThat(result.errors()).anyMatch(e -> e.startsWith("공고 #1: careerLevel"));
        assertThat(result.errors()).anyMatch(e -> e.startsWith("공고 #2: jobplanetRating"));
        assertThat(result.items()).singleElement()
                .satisfies(item -> assertThat(item.jobplanetRating()).isEqualByComparingTo(new BigDecimal("3.8")));
    }

    @Test
    void nonHttpUrlRejected() {
        JobPostingParseResultDTO result = parser.parse("""
                {"version": 1, "postings": [
                  {"companyName": "A", "positionTitle": "p", "postingUrl": "javascript:alert(1)"}
                ]}
                """);

        assertThat(result.items()).isEmpty();
        assertThat(result.errors()).contains("공고 #1: postingUrl은 http(s) 주소여야 합니다");
    }

    @Test
    void notJsonIsError() {
        assertThat(parser.parse("공고를 못 찾았어요").errors()).isNotEmpty();
        assertThat(parser.parse("{\"version\": 1}").errors()).contains("postings 배열이 필요합니다");
    }
}
