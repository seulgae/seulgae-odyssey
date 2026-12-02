package com.seulgae.odyssey.article.entity;

import java.time.LocalDate;
import java.util.List;

/**
 * AI 답변에서 읽어 검사를 마친 기사 후보 한 건. (저장 전)
 *
 * @param title (String) 기사 제목
 * @param url (String) 기사 원문 링크
 * @param source (String) 언론사·매체 (없으면 null)
 * @param publishedOn (LocalDate) 발행일 (모르면 null)
 * @param summary (String) 요약 (없으면 null)
 * @param whyItMatters (String) 지원자 입장에서 중요한 이유 (없으면 null)
 * @param tags (List&lt;String&gt;) 태그
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see Article
 */
public record ArticleDraft(String title, String url, String source, LocalDate publishedOn, String summary,
                           String whyItMatters, List<String> tags) {
}
