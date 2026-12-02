package com.seulgae.odyssey.article.dto;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * "AI 로 기사 찾기" 프롬프트 조건.
 *
 * @param keywords (List&lt;String&gt;) 관심 키워드 (비어 있으면 Java·Spring·AI 백엔드)
 * @param days (Integer) 최근 며칠 안의 기사 (비어 있으면 30일)
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see com.seulgae.odyssey.article.service.ArticleService#findPrompt(Long, ArticleFindRequestDTO)
 */
public record ArticleFindRequestDTO(
        @Size(max = 10, message = "키워드는 10개까지 넣을 수 있습니다") List<@Size(max = 40) String> keywords,
        @Min(value = 1, message = "기간은 1일 이상이어야 합니다")
        @Max(value = 365, message = "기간은 365일 이하여야 합니다") Integer days) {
}
