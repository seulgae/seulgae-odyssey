package com.seulgae.odyssey.article.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * AI 답변 원문 붙여넣기.
 *
 * @param rawText (String) AI 답변 원문 (```json 블록 포함)
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see com.seulgae.odyssey.article.service.ArticleService
 */
public record ArticleRawTextDTO(
        @NotBlank(message = "AI 답변을 붙여넣어 주세요")
        @Size(max = 100_000, message = "AI 답변이 너무 깁니다") String rawText) {
}
