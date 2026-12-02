package com.seulgae.odyssey.article.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * 고르기 전 기사 후보 한 건.
 *
 * @param number (int) 후보 번호 (1부터, AI 답변의 순서)
 * @param title (String) 제목
 * @param url (String) 원문 링크
 * @param source (String) 매체
 * @param publishedOn (LocalDate) 발행일
 * @param summary (String) 요약
 * @param whyItMatters (String) 지원자 입장에서 중요한 이유
 * @param tags (List&lt;String&gt;) 태그
 * @param duplicate (boolean) 이미 스크랩한 기사인지
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see ArticlePreviewDTO
 */
public record ArticleCandidateDTO(int number, String title, String url, String source, LocalDate publishedOn,
                                  String summary, String whyItMatters, List<String> tags, boolean duplicate) {
}
