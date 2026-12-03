package com.seulgae.odyssey.book.dto;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * 내가 등록한 문제집 선택 삭제 요청.
 *
 * @param ids (List&lt;Long&gt;) 지울 문제집 ID (내가 등록한 것만 지워지고 나머지는 무시)
 * @author seulgae
 * @version 1.0, 내가 등록한 문제집 선택 삭제
 * @see com.seulgae.odyssey.book.service.BookService#deleteSelected(Long, List)
 */
public record BookBulkDeleteRequestDTO(
        @NotEmpty(message = "지울 문제집을 골라 주세요")
        @Size(max = 500, message = "한 번에 500개까지 지울 수 있습니다") List<@NotNull @Positive Long> ids) {
}
