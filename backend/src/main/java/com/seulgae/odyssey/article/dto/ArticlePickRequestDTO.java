package com.seulgae.odyssey.article.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 기사 후보 중 하나를 골라 스크랩한다. 서버는 원문을 다시 읽어 검사한다.
 *
 * @param rawText (String) AI 답변 원문 (미리보기에 쓴 것과 같은 것)
 * @param number (Integer) 고른 후보 번호 (1부터)
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see com.seulgae.odyssey.article.service.ArticleService#pick(Long, String, int)
 */
public record ArticlePickRequestDTO(
        @NotBlank(message = "AI 답변을 붙여넣어 주세요")
        @Size(max = 100_000, message = "AI 답변이 너무 깁니다") String rawText,
        @NotNull(message = "고른 기사 번호가 필요합니다")
        @Min(value = 1, message = "기사 번호는 1 이상이어야 합니다") Integer number) {
}
