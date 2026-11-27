package com.seulgae.odyssey.book.dto;

import java.util.List;

import jakarta.validation.constraints.Size;

/**
 * 문제집 정보 수정 요청 (등록자만). 보내지 않은 값(null)은 그대로 둔다.
 *
 * @param title (String) 새 제목
 * @param description (String) 새 설명 (빈 문자열이면 지움)
 * @param tags (List&lt;String&gt;) 새 태그
 * @param hidden (Boolean) 숨김 여부
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.BookService#update(Long, Long, BookInfoRequestDTO)
 */
public record BookInfoRequestDTO(
        @Size(max = 200, message = "제목은 200자 이하여야 합니다.") String title,
        @Size(max = 1000, message = "설명은 1000자 이하여야 합니다.") String description,
        @Size(max = 20, message = "태그는 20개 이하여야 합니다.") List<String> tags,
        Boolean hidden) {
}
