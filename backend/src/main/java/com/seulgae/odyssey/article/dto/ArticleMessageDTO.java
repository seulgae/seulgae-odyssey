package com.seulgae.odyssey.article.dto;

import java.time.OffsetDateTime;

/**
 * 토론 메시지 한 건.
 *
 * @param id (Long) 메시지 ID
 * @param role (String) ME / AI
 * @param content (String) 내용
 * @param createdAt (OffsetDateTime) 쓴 시각
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see ArticleDetailDTO
 */
public record ArticleMessageDTO(Long id, String role, String content, OffsetDateTime createdAt) {
}
