package com.seulgae.odyssey.posting.service.impl;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.seulgae.odyssey.posting.dto.JobFilterDTO;
import com.seulgae.odyssey.posting.entity.CareerLevel;
import com.seulgae.odyssey.posting.entity.CompanyType;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * 검색 조건으로 "채용 공고 찾기" GPT 프롬프트를 만든다.
 *
 * <p>템플릿({@code prompts/job-posting.md})의 자리표시자를 채운다.
 * {@code {{TODAY}}}, {@code {{COUNT}}}, {@code {{CONDITIONS}}}, {@code {{EXCLUDE_URLS}}}.
 * 조건은 고정된 순서로 한 줄씩 넣고, 비어 있는 조건은 줄을 만들지 않는다.
 * 새 조건을 추가하려면 {@link #conditionLines(JobFilterDTO)}에 한 줄 렌더러를 더하면 된다.</p>
 *
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.dto.JobFilterDTO
 */
@Component
public class JobPostingPromptBuilder {

    private static final String TEMPLATE_PATH = "prompts/job-posting.md";
    private static final String NO_CONDITION = "- (특별한 조건 없음: 국내 IT 개발 직군 공고)";

    private final String template;

    public JobPostingPromptBuilder() {
        this.template = loadTemplate();
    }

    /**
     * 프롬프트를 만든다.
     *
     * @param filter (JobFilterDTO) 검색 조건 (정리 전이어도 된다)
     * @param today (LocalDate) 기준일 (한국 시간)
     * @param excludeUrls (List&lt;String&gt;) 이미 등록된 공고 링크 (다시 가져오지 않게)
     * @return GPT에 붙여넣을 프롬프트
     */
    public String build(JobFilterDTO filter, LocalDate today, List<String> excludeUrls) {
        JobFilterDTO f = filter.normalized();
        List<String> lines = conditionLines(f);
        String conditions = lines.isEmpty() ? NO_CONDITION : String.join("\n", lines);
        String exclude = excludeUrls == null || excludeUrls.isEmpty() ? "- (없음)"
                : excludeUrls.stream().map(url -> "- " + url.replaceAll("\\s", "")).collect(Collectors.joining("\n"));
        return template
                .replace("{{TODAY}}", today.toString())
                .replace("{{COUNT}}", String.valueOf(f.count()))
                .replace("{{CONDITIONS}}", conditions)
                .replace("{{EXCLUDE_URLS}}", exclude);
    }

    // 조건 → 문장. 순서: 직무 키워드 → 경력 → 기업 형태 → 평점 → 직원 수 → 근무 지역 → 재택
    private static List<String> conditionLines(JobFilterDTO f) {
        List<String> lines = new ArrayList<>();
        if (!f.keywords().isEmpty()) {
            lines.add("- 직무 키워드: " + String.join(", ", f.keywords()) + " 중 하나 이상과 관련된 공고");
        }
        if (!f.careerLevels().isEmpty()) {
            lines.add("- 경력: " + labels(f.careerLevels(), CareerLevel::label) + " (경력 무관 공고도 포함)");
        }
        if (!f.companyTypes().isEmpty()) {
            lines.add("- 기업 형태: " + labels(f.companyTypes(), CompanyType::label));
        }
        if (f.minRating() != null) {
            lines.add("- 잡플래닛 평점 " + f.minRating().setScale(1, RoundingMode.HALF_UP).toPlainString()
                    + " 이상 (평점을 확인하지 못하면 제외하지 말고 jobplanetRating 을 비워 둔다)");
        }
        if (f.minEmployees() != null && f.minEmployees() > 0) {
            lines.add("- 직원 수 " + f.minEmployees()
                    + "명 이상 (확인하지 못하면 제외하지 말고 employeeCount 를 비워 둔다)");
        }
        if (!f.regions().isEmpty()) {
            lines.add("- 근무 지역: " + String.join(", ", f.regions()));
        }
        if (Boolean.TRUE.equals(f.remoteOk())) {
            lines.add("- 재택·원격 근무 가능한 공고를 우선한다");
        }
        return lines;
    }

    private static <T> String labels(List<T> values, Function<T, String> label) {
        return values.stream().map(label).collect(Collectors.joining(", "));
    }

    private static String loadTemplate() {
        try {
            return new ClassPathResource(TEMPLATE_PATH).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("채용 공고 프롬프트 파일을 읽을 수 없습니다.", e);
        }
    }
}
