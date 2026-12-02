package com.seulgae.odyssey.article.dto;

import jakarta.validation.constraints.Size;

/**
 * 내 코멘트 고쳐 쓰기.
 *
 * @param comment (String) 코멘트 (비우면 지운다)
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see com.seulgae.odyssey.article.service.ArticleService#writeComment(Long, Long, String)
 */
public record ArticleCommentRequestDTO(@Size(max = 4000, message = "코멘트는 4000자 이하여야 합니다") String comment) {
}
