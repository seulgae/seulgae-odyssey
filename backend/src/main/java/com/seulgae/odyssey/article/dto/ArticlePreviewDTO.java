package com.seulgae.odyssey.article.dto;

import java.util.List;

/**
 * AI 답변 미리보기: 고를 수 있는 후보와 읽지 못한 항목의 오류.
 *
 * @param candidates (List&lt;ArticleCandidateDTO&gt;) 형식이 맞는 후보
 * @param errors (List&lt;String&gt;) 형식이 틀린 항목의 오류 (예: "기사 #2: url이 필요합니다")
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see com.seulgae.odyssey.article.service.ArticleService#preview(Long, String)
 */
public record ArticlePreviewDTO(List<ArticleCandidateDTO> candidates, List<String> errors) {
}
