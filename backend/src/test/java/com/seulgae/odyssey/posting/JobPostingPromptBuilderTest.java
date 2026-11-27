package com.seulgae.odyssey.posting;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.seulgae.odyssey.posting.dto.JobFilterDTO;
import com.seulgae.odyssey.posting.entity.CareerLevel;
import com.seulgae.odyssey.posting.entity.CompanyType;
import com.seulgae.odyssey.posting.service.impl.JobPostingPromptBuilder;
import org.junit.jupiter.api.Test;

class JobPostingPromptBuilderTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 27);

    private final JobPostingPromptBuilder builder = new JobPostingPromptBuilder();

    private static JobFilterDTO full() {
        return new JobFilterDTO(List.of("Java", "Spring"), List.of(CareerLevel.NEW, CareerLevel.JUNIOR),
                new BigDecimal("3.5"), 100, List.of(CompanyType.MIDSIZE, CompanyType.STARTUP),
                List.of("서울", "경기"), true, 10);
    }

    // 프롬프트에서 "## 조건" ~ 다음 "## " 사이
    private static String conditions(String prompt) {
        int start = prompt.indexOf("## 조건");
        int end = prompt.indexOf("\n## ", start + 1);
        return prompt.substring(start, end);
    }

    @Test
    void allConditionsRendered() {
        String prompt = builder.build(full(), TODAY, List.of());

        String c = conditions(prompt);
        String[] expected = {
                "- 직무 키워드: Java, Spring 중 하나 이상과 관련된 공고",
                "- 경력: 신입, 1~3년 (경력 무관 공고도 포함)",
                "- 기업 형태: 중견, 스타트업",
                "- 잡플래닛 평점 3.5 이상 (평점을 확인하지 못하면 제외하지 말고 jobplanetRating 을 비워 둔다)",
                "- 직원 수 100명 이상 (확인하지 못하면 제외하지 말고 employeeCount 를 비워 둔다)",
                "- 근무 지역: 서울, 경기",
                "- 재택·원격 근무 가능한 공고를 우선한다",
        };
        int last = -1;
        for (String line : expected) {
            int at = c.indexOf(line);
            assertThat(at).as(line).isGreaterThan(last);
            last = at;
        }
        assertThat(prompt).contains("10건").contains("2026-11-27").doesNotContain("{{");
    }

    @Test
    void emptyFilterRendersNoConditionLines() {
        String c = conditions(builder.build(JobFilterDTO.empty(), TODAY, List.of()));

        assertThat(c).contains("특별한 조건 없음")
                .doesNotContain("null").doesNotContain("직무 키워드").doesNotContain("명 이상")
                .doesNotContain("평점").doesNotContain("경력:").doesNotContain("근무 지역");
    }

    @Test
    void userInputCannotBreakPrompt() {
        JobFilterDTO filter = new JobFilterDTO(List.of("Java\n```json", "{x}", "# 제목"), null, null, null,
                null, List.of("서울`"), null, null);

        String c = conditions(builder.build(filter, TODAY, List.of()));

        assertThat(c).doesNotContain("```").doesNotContain("{x}").doesNotContain("# 제목").doesNotContain("`")
                .contains("Java json").contains("x").contains("제목").contains("근무 지역: 서울");
    }

    @Test
    void countDefaultsAndExcludeList() {
        String withExclude = builder.build(JobFilterDTO.empty(), TODAY,
                List.of("https://a.com/1", "https://b.com/2"));
        String noExclude = builder.build(JobFilterDTO.empty(), TODAY, List.of());

        assertThat(withExclude).contains("10건").contains("- https://a.com/1").contains("- https://b.com/2");
        assertThat(noExclude).contains("- (없음)");
    }

    @Test
    void normalizedTrimsAndDedupes() {
        JobFilterDTO filter = new JobFilterDTO(List.of(" java ", "java", "", "a".repeat(40)),
                List.of(CareerLevel.ANY, CareerLevel.MID), null, null, null, null, null, null).normalized();

        assertThat(filter.keywords()).containsExactly("java", "a".repeat(30));
        assertThat(filter.careerLevels()).containsExactly(CareerLevel.MID);
        assertThat(filter.count()).isEqualTo(10);
        assertThat(filter.regions()).isEmpty();
        assertThat(filter.companyTypes()).isEmpty();
        assertThat(filter.remoteOk()).isFalse();
    }
}
