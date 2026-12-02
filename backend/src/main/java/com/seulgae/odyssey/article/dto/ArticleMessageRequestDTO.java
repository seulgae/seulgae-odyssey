package com.seulgae.odyssey.article.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 토론에 내 생각 남기기.
 *
 * @param content (String) 내용
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see com.seulgae.odyssey.article.service.ArticleService#addMyMessage(Long, Long, String)
 */
public record ArticleMessageRequestDTO(
        @NotBlank(message = "내용을 적어 주세요")
        @Size(max = 4000, message = "메시지는 4000자 이하여야 합니다") String content) {
}
