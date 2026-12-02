package com.seulgae.odyssey.article.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 스크랩 상세: 기사 정보, 내 코멘트, 토론.
 *
 * @param id (Long) 기사 ID
 * @param title (String) 제목
 * @param source (String) 매체
 * @param url (String) 원문 링크
 * @param publishedOn (LocalDate) 발행일
 * @param summary (String) 요약
 * @param whyItMatters (String) 지원자 입장에서 중요한 이유
 * @param tags (List&lt;String&gt;) 태그
 * @param myComment (String) 내 코멘트
 * @param createdAt (OffsetDateTime) 스크랩한 시각
 * @param messages (List&lt;ArticleMessageDTO&gt;) 토론 (쓴 순서)
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see com.seulgae.odyssey.article.service.ArticleService#detail(Long, Long)
 */
public record ArticleDetailDTO(Long id, String title, String source, String url, LocalDate publishedOn,
                               String summary, String whyItMatters, List<String> tags, String myComment,
                               OffsetDateTime createdAt, List<ArticleMessageDTO> messages) {
}
