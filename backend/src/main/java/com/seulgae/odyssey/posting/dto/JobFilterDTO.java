package com.seulgae.odyssey.posting.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.seulgae.odyssey.posting.entity.CareerLevel;
import com.seulgae.odyssey.posting.entity.CompanyType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * 채용 공고 검색 조건. GPT 프롬프트 생성과 공고 목록 필터가 함께 쓴다.
 * 비어 있는(null·빈 목록) 조건은 "조건 없음"으로 본다.
 *
 * @param keywords (List&lt;String&gt;) 직무 키워드 (OR)
 * @param careerLevels (List&lt;CareerLevel&gt;) 경력 (ANY 제외, OR)
 * @param minRating (BigDecimal) 잡플래닛 최소 평점 (0.0~5.0)
 * @param minEmployees (Integer) 최소 직원 수
 * @param companyTypes (List&lt;CompanyType&gt;) 기업 형태 (OR)
 * @param regions (List&lt;String&gt;) 근무 지역 (OR)
 * @param remoteOk (Boolean) 재택·원격 가능
 * @param count (Integer) 프롬프트로 찾을 공고 수 (1~20, 기본 10)
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.service.impl.JobPostingPromptBuilder
 */
public record JobFilterDTO(
        @Size(max = 10, message = "직무 키워드는 10개 이하여야 합니다.") List<String> keywords,
        List<CareerLevel> careerLevels,
        @DecimalMin(value = "0.0", message = "평점은 0.0 이상이어야 합니다.")
        @DecimalMax(value = "5.0", message = "평점은 5.0 이하여야 합니다.") BigDecimal minRating,
        @Min(value = 0, message = "직원 수는 0 이상이어야 합니다.") Integer minEmployees,
        List<CompanyType> companyTypes,
        @Size(max = 10, message = "근무 지역은 10개 이하여야 합니다.") List<String> regions,
        Boolean remoteOk,
        @Min(value = 1, message = "건수는 1 이상이어야 합니다.")
        @Max(value = 20, message = "건수는 20 이하여야 합니다.") Integer count) {

    /** 기본 공고 수 */
    public static final int DEFAULT_COUNT = 10;
    private static final int MAX_TEXT = 30;
    private static final int MAX_ITEMS = 10;

    /**
     * 아무 조건도 없는 필터.
     *
     * @return 빈 필터 (건수 10)
     */
    public static JobFilterDTO empty() {
        return new JobFilterDTO(List.of(), List.of(), null, null, List.of(), List.of(), false, DEFAULT_COUNT);
    }

    /**
     * 저장·프롬프트에 쓰도록 값을 정리한다.
     * 키워드·지역은 줄바꿈·백틱·중괄호·# 를 지우고 30자로 자르며 빈 값·중복(대소문자 무시)을 뺀다.
     *
     * @return 정리한 필터 (null 목록은 빈 목록, 건수 없으면 10)
     */
    public JobFilterDTO normalized() {
        List<CareerLevel> careers = careerLevels == null ? List.of()
                : careerLevels.stream().filter(c -> c != null && c != CareerLevel.ANY).distinct().toList();
        List<CompanyType> types = companyTypes == null ? List.of()
                : companyTypes.stream().filter(t -> t != null).distinct().toList();
        BigDecimal rating = minRating == null ? null : minRating.setScale(1, RoundingMode.HALF_UP);
        return new JobFilterDTO(cleanTexts(keywords), careers, rating, minEmployees, types, cleanTexts(regions),
                Boolean.TRUE.equals(remoteOk), count == null ? DEFAULT_COUNT : count);
    }

    /**
     * 프롬프트에 넣어도 형식이 깨지지 않게 글자를 정리한다.
     *
     * @param text (String) 사용자 입력
     * @return 한 줄로 정리한 글 (30자 이하, 비면 빈 문자열)
     */
    public static String cleanText(String text) {
        if (text == null) {
            return "";
        }
        String cleaned = text.replaceAll("[\\r\\n\\t]", " ").replaceAll("[`{}#]", "")
                .replaceAll(" {2,}", " ").strip();
        return cleaned.length() > MAX_TEXT ? cleaned.substring(0, MAX_TEXT).strip() : cleaned;
    }

    private static List<String> cleanTexts(List<String> values) {
        if (values == null) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (String value : values) {
            String cleaned = cleanText(value);
            if (!cleaned.isEmpty() && seen.add(cleaned.toLowerCase(Locale.ROOT)) && result.size() < MAX_ITEMS) {
                result.add(cleaned);
            }
        }
        return List.copyOf(result);
    }
}
