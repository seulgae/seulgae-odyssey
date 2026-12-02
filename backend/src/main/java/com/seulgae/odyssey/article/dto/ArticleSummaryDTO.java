package com.seulgae.odyssey.article.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 스크랩 목록의 한 줄.
 *
 * @param id (Long) 기사 ID
 * @param title (String) 제목
 * @param source (String) 매체
 * @param url (String) 원문 링크
 * @param publishedOn (LocalDate) 발행일
 * @param summary (String) 요약
 * @param tags (List&lt;String&gt;) 태그
 * @param myComment (String) 내 코멘트
 * @param messageCount (long) 토론 메시지 수
 * @param createdAt (OffsetDateTime) 스크랩한 시각
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see com.seulgae.odyssey.article.service.ArticleService#list(Long)
 */
public record ArticleSummaryDTO(Long id, String title, String source, String url, LocalDate publishedOn,
                                String summary, List<String> tags, String myComment, long messageCount,
                                OffsetDateTime createdAt) {
}
