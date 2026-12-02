package com.seulgae.odyssey.article.dto;

/**
 * AI 에 붙여넣을 프롬프트.
 *
 * @param prompt (String) 프롬프트
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see com.seulgae.odyssey.article.service.ArticleService
 */
public record ArticlePromptDTO(String prompt) {
}
